package com.shopora.service;

import com.shopora.dto.AuthDtos.*;
import com.shopora.entity.User;
import com.shopora.repository.UserRepository;
import com.shopora.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final long OTP_EXPIRY_MS = 5 * 60 * 1000L; // 5 minutes
    private static final long RESEND_COOLDOWN_MS = 60 * 1000L; // 60 seconds
    private static final long RESET_TOKEN_EXPIRY_MS = 10 * 60 * 1000L; // 10 minutes
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Long> cooldownTracker = new ConcurrentHashMap<>();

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
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = normalizeEmail(req.email());
        if (normalizedEmail.isEmpty() || req.password() == null || req.password().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter both your email and password.");
        }

        // Strict email lookup: never compare email against username/name
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Login rejected: no account found for submitted email.");
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
                });

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            log.warn("Login rejected: password mismatch for user id={}", user.getId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getName());
        return new AuthResponse(true, token, toSummary(user), "Login successful.");
    }

    public AuthResponse register(RegisterRequest req) {
        String name = req.name() == null ? "" : req.name().trim();
        String email = normalizeEmail(req.email());
        String phone = (req.phone() == null || req.phone().isBlank()) ? "+91 98765 00000" : req.phone().trim();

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
        user.setId("user-" + System.currentTimeMillis());
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        userRepository.save(user);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getName());
        return new AuthResponse(true, token, toSummary(user), "Account created successfully.");
    }

    public Map<String, Object> forgotPassword(ForgotPasswordRequest req) {
        String email = normalizeEmail(req.email());
        enforceResendCooldown(email);
        issueAndSendOtp(email);

        return Map.of(
                "success", true,
                "message", "OTP has been sent to your registered email address.",
                "expiresInSeconds", OTP_EXPIRY_MS / 1000,
                "resendCooldownSeconds", RESEND_COOLDOWN_MS / 1000
        );
    }

    public Map<String, Object> resendOtp(ResendOtpRequest req) {
        String email = normalizeEmail(req.email());
        enforceResendCooldown(email);
        issueAndSendOtp(email);

        return Map.of(
                "success", true,
                "message", "OTP has been sent to your registered email address.",
                "expiresInSeconds", OTP_EXPIRY_MS / 1000,
                "resendCooldownSeconds", RESEND_COOLDOWN_MS / 1000
        );
    }

    public Map<String, Object> verifyOtp(VerifyOtpRequest req) {
        String email = normalizeEmail(req.email());
        String otp = req.otp() == null ? "" : req.otp().trim();

        User user = userRepository.findByEmailIgnoreCase(email)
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

    public Map<String, Object> resetPassword(ResetPasswordRequest req) {
        String email = normalizeEmail(req.email());
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirm Password must match New Password.");
        }
        String pwError = validatePasswordPolicy(req.newPassword());
        if (pwError != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, pwError);
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired password reset session."));

        String providedHash = sha256Hex(req.resetToken());
        if (!user.isOtpUsed()
                || user.getResetTokenHash() == null
                || user.getResetTokenExpiresAt() == null
                || System.currentTimeMillis() > user.getResetTokenExpiresAt()
                || !MessageDigest.isEqual(providedHash.getBytes(StandardCharsets.UTF_8), user.getResetTokenHash().getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password reset authorization is invalid or expired. Please request a new OTP.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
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

    private void enforceResendCooldown(String email) {
        Long lastSent = cooldownTracker.get(email);
        long now = System.currentTimeMillis();
        if (lastSent != null && (now - lastSent) < RESEND_COOLDOWN_MS) {
            long waitSec = (RESEND_COOLDOWN_MS - (now - lastSent) + 999L) / 1000L;
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait " + waitSec + " seconds before requesting another verification code."
            );
        }
    }

    private void issueAndSendOtp(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No registered account found for this email address. Please create an account first."
                ));

        emailService.ensureSmtpConfigured();

        int code = 100000 + secureRandom.nextInt(900000);
        String otp = String.valueOf(code);

        // Send email first so failed SMTP delivery does not invalidate previous valid state or lock cooldown
        emailService.sendOtpEmail(user.getEmail(), otp, user.getName());

        long now = System.currentTimeMillis();
        cooldownTracker.put(email, now);

        user.setOtpHash(passwordEncoder.encode(otp));
        user.setOtpExpiresAt(now + OTP_EXPIRY_MS);
        user.setOtpUsed(false);
        user.setOtpAttempts(0);
        user.setLastOtpSentAt(now);
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private UserSummary toSummary(User u) {
        return new UserSummary(u.getId(), u.getName(), u.getEmail(), u.getPhone());
    }

    private String validatePasswordPolicy(String password) {
        if (password == null || password.length() < 8) return "Password must be at least 8 characters long.";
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
