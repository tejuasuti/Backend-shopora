package com.shopora.service;

import com.shopora.dto.AuthDtos.*;
import com.shopora.entity.User;
import com.shopora.repository.UserRepository;
import com.shopora.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;

@Service
public class AuthService {

    private static final long OTP_EXPIRY_MS = 5 * 60 * 1000L; // 5 minutes
    private static final long RESEND_COOLDOWN_MS = 60 * 1000L; // 60 seconds
    private static final long RESET_TOKEN_EXPIRY_MS = 10 * 60 * 1000L; // 10 minutes
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.dummyPasswordHash = passwordEncoder.encode(java.util.UUID.randomUUID().toString());
    }

    public AuthResponse login(LoginRequest req, User.Role requiredRole) {
        String normalizedEmail = normalizeEmail(req.email());
        if (normalizedEmail.isEmpty() || req.password() == null || req.password().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter both your email and password.");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        boolean matches = req.password().getBytes(StandardCharsets.UTF_8).length <= 72
                && passwordEncoder.matches(req.password(), user == null ? dummyPasswordHash : user.getPasswordHash());
        if (!matches || user == null || user.getRole() != requiredRole || requiresDemoPasswordReset(user)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        String token = jwtService.generateToken(user.getId(), user.getSessionVersion());
        return new AuthResponse(true, token, toSummary(user), "Login successful.");
    }

    public AuthResponse register(RegisterRequest req) {
        String name = req.name() == null ? "" : req.name().trim();
        String email = normalizeEmail(req.email());
        String phone = req.phone().trim();
        validatePhone(phone);

        if (name.isEmpty() || email.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid name and email address.");
        }
        String pwError = validatePasswordPolicy(req.password());
        if (pwError != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, pwError);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        User user = new User();
        user.setId(java.util.UUID.randomUUID().toString());
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        try {
            userRepository.saveAndFlush(user);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            if (userRepository.existsByEmailIgnoreCase(email)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
            }
            throw ex;
        }

        String token = jwtService.generateToken(user.getId(), user.getSessionVersion());
        return new AuthResponse(true, token, toSummary(user), "Account created successfully.");
    }

    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> forgotPassword(ForgotPasswordRequest req) {
        String email = normalizeEmail(req.email());
        issueAndSendOtp(email);

        return Map.of(
                "success", true,
                "message", "If the address is registered, a verification code will be sent.",
                "expiresInSeconds", OTP_EXPIRY_MS / 1000,
                "resendCooldownSeconds", RESEND_COOLDOWN_MS / 1000
        );
    }

    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> resendOtp(ResendOtpRequest req) {
        String email = normalizeEmail(req.email());
        issueAndSendOtp(email);

        return Map.of(
                "success", true,
                "message", "If the address is registered, a verification code will be sent.",
                "expiresInSeconds", OTP_EXPIRY_MS / 1000,
                "resendCooldownSeconds", RESEND_COOLDOWN_MS / 1000
        );
    }

    @org.springframework.transaction.annotation.Transactional(noRollbackFor = ResponseStatusException.class)
    public Map<String, Object> verifyOtp(VerifyOtpRequest req) {
        String email = normalizeEmail(req.email());
        String otp = req.otp() == null ? "" : req.otp().trim();

        User user = userRepository.lockByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code."));

        if (user.getOtpHash() == null || user.isOtpUsed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code.");
        }
        if (user.getOtpExpiresAt() == null || System.currentTimeMillis() > user.getOtpExpiresAt()) {
            user.setOtpHash(null);
            user.setOtpExpiresAt(null);
            userRepository.save(user);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification code has expired. Please request a new one.");
        }
        if (user.getOtpAttempts() >= MAX_OTP_ATTEMPTS) {
            user.setOtpHash(null);
            user.setOtpExpiresAt(null);
            userRepository.save(user);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Please request a new verification code.");
        }

        if (!passwordEncoder.matches(otp, user.getOtpHash())) {
            int attempts = user.getOtpAttempts() + 1;
            user.setOtpAttempts(attempts);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                user.setOtpHash(null);
                user.setOtpExpiresAt(null);
                userRepository.save(user);
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Please request a new verification code.");
            }
            userRepository.save(user);
            int remaining = MAX_OTP_ATTEMPTS - attempts;
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Incorrect verification code. " + remaining + " attempt" + (remaining == 1 ? "" : "s") + " remaining."
            );
        }

        String rawResetToken = generateHexToken(32);
        user.setOtpHash(null);
        user.setOtpUsed(true);
        user.setOtpAttempts(0);
        user.setResetTokenHash(sha256Hex(rawResetToken));
        user.setResetTokenExpiresAt(System.currentTimeMillis() + RESET_TOKEN_EXPIRY_MS);
        userRepository.save(user);

        return Map.of(
                "success", true,
                "message", "Email verified successfully.",
                "resetToken", rawResetToken
        );
    }

    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> resetPassword(ResetPasswordRequest req) {
        String email = normalizeEmail(req.email());
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirm Password must match New Password.");
        }
        String pwError = validatePasswordPolicy(req.newPassword());
        if (pwError != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, pwError);
        }

        User user = userRepository.lockByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired password reset session."));

        String providedHash = sha256Hex(req.resetToken());
        if (!user.isOtpUsed()
                || user.getResetTokenHash() == null
                || user.getResetTokenExpiresAt() == null
                || System.currentTimeMillis() > user.getResetTokenExpiresAt()
                || !MessageDigest.isEqual(providedHash.getBytes(StandardCharsets.UTF_8), user.getResetTokenHash().getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password reset authorization is invalid or expired. Please request a new OTP.");
        }

        replacePassword(user, req.newPassword());
        user.setOtpHash(null);
        user.setOtpExpiresAt(null);
        user.setOtpUsed(false);
        user.setOtpAttempts(0);
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);

        return Map.of(
                "success", true,
                "message", "Password Reset Successfully"
        );
    }

    public UserSummary getProfileByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found."));
        return toSummary(user);
    }

    private void issueAndSendOtp(String email) {
        User user = userRepository.lockByEmail(email).orElse(null);
        if (user == null || user.getLastOtpSentAt() != null
                && System.currentTimeMillis() - user.getLastOtpSentAt() < RESEND_COOLDOWN_MS) return;

        int code = 100000 + secureRandom.nextInt(900000);
        String otp = String.valueOf(code);

        // Send email first so failed SMTP delivery does not invalidate previous valid state or lock cooldown
        try {
            emailService.sendOtpEmail(user.getEmail(), otp, user.getName());
        } catch (ResponseStatusException deliveryFailure) {
            // The mail service logs delivery failures. The public response stays generic.
            return;
        }

        long now = System.currentTimeMillis();

        user.setOtpHash(passwordEncoder.encode(otp));
        user.setOtpExpiresAt(now + OTP_EXPIRY_MS);
        user.setOtpUsed(false);
        user.setOtpAttempts(0);
        user.setLastOtpSentAt(now);
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
    }

    @org.springframework.transaction.annotation.Transactional
    public void logout(String email) {
        userRepository.lockByEmail(email).ifPresent(User::revokeSessions);
    }

    @org.springframework.transaction.annotation.Transactional
    public void changePassword(String email, PasswordChangeRequest req) {
        User user = userRepository.lockByEmail(email).orElseThrow();
        String validationError = validatePasswordPolicy(req.newPassword());
        if (validationError != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, validationError);
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Passwords must match.");
        }
        if (req.currentPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        replacePassword(user, req.newPassword());
        user.setOtpHash(null);
        user.setResetTokenHash(null);
    }

    private void replacePassword(User user, String password) {
        user.setPasswordHash(passwordEncoder.encode(password));
        user.revokeSessions();
    }

    private boolean requiresDemoPasswordReset(User user) {
        if (user.getSessionVersion() != 0) return false;
        return ("user-1".equals(user.getId()) && "alex.morgan@email.com".equalsIgnoreCase(user.getEmail()))
                || ("user-2".equals(user.getId()) && "demo@shopora.com".equalsIgnoreCase(user.getEmail()));
    }

    @org.springframework.transaction.annotation.Transactional
    public UserSummary updateContact(String email, ContactUpdate update, boolean customersOnly) {
        User user = userRepository.lockByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        if (customersOnly && user.getRole() != User.Role.ROLE_CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found.");
        }
        String phone = update.phone().strip();
        validatePhone(phone);
        user.setPhone(phone);
        user.setName(update.name().strip());
        return toSummary(user);
    }

    private void validatePhone(String phone) {
        int digits = phone.replaceAll("[^0-9]", "").length();
        if (digits < 7 || digits > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid phone number.");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private UserSummary toSummary(User u) {
        return new UserSummary(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole().name());
    }

    public String validatePasswordPolicy(String password) {
        if (password == null || password.length() < 8) return "Password must be at least 8 characters long.";
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) return "Password exceeds the 72-byte limit.";
        if (!password.matches(".*[A-Z].*")) return "Password must contain at least one uppercase letter.";
        if (!password.matches(".*[a-z].*")) return "Password must contain at least one lowercase letter.";
        if (!password.matches(".*[0-9].*")) return "Password must contain at least one number.";
        if (!password.matches(".*[^A-Za-z0-9].*")) return "Password must contain at least one special character.";
        return null;
    }

    private String generateHexToken(int numBytes) {
        byte[] bytes = new byte[numBytes];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
