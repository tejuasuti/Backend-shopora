package com.shopora.controller;

import com.shopora.dto.AuthDtos.*;
import com.shopora.service.AuthService;
import com.shopora.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.time.Duration;
import com.shopora.entity.User;
import com.shopora.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Value("${app.session.secure:true}")
    private boolean secureCookie;
    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    public AuthController(AuthService authService, RateLimitService rateLimitService) {
        this.authService = authService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        enforceRateLimit("login:" + getIp(httpReq), 20);
        enforceRateLimit("login-email:" + req.email(), 10);
        return session(authService.login(req, User.Role.ROLE_CUSTOMER), req.rememberMe(), HttpStatus.OK);
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> adminLogin(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        enforceRateLimit("login:" + getIp(httpReq), 20);
        enforceRateLimit("login-email:" + req.email(), 10);
        return session(authService.login(req, User.Role.ROLE_ADMIN), req.rememberMe(), HttpStatus.OK);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest httpReq) {
        enforceRateLimit("register:" + getIp(httpReq), 10);
        return session(authService.register(req), false, HttpStatus.CREATED);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("forgot:" + getIp(httpReq), 10);
        enforceRateLimit("otp-email:" + req.email(), 5);
        return ResponseEntity.ok(authService.forgotPassword(req));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, Object>> resendOtp(
            @Valid @RequestBody ResendOtpRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("resend:" + getIp(httpReq), 10);
        enforceRateLimit("otp-email:" + req.email(), 5);
        return ResponseEntity.ok(authService.resendOtp(req));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("verify:" + getIp(httpReq), 15);
        return ResponseEntity.ok(authService.verifyOtp(req));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("reset:" + getIp(httpReq), 10);
        return ResponseEntity.ok(authService.resetPassword(req));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized or expired session token.");
        }
        UserSummary user = authService.getProfileByEmail(authentication.getName());
        return ResponseEntity.ok(Map.of("success", true, "user", user));
    }

    @PatchMapping("/me")
    public Map<String, Object> updateProfile(Authentication authentication, @Valid @RequestBody ContactUpdate request) {
        return Map.of("user", authService.updateContact(authentication.getName(), request, false));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        authService.logout(authentication.getName());
        return endSession();
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(Authentication authentication, @Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(authentication.getName(), request);
        return endSession();
    }

    private ResponseEntity<Void> endSession() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<AuthResponse> session(AuthResponse data, boolean remember, HttpStatus status) {
        return ResponseEntity.status(status).header(HttpHeaders.SET_COOKIE,
                cookie(data.token(), remember ? Duration.ofMillis(expirationMs) : Duration.ofSeconds(-1)))
                .body(new AuthResponse(true, null, data.user(), data.message()));
    }

    private String cookie(String token, Duration maxAge) {
        return ResponseCookie.from(JwtAuthenticationFilter.SESSION_COOKIE, token)
                .httpOnly(true).secure(secureCookie).sameSite("Lax").path("/api").maxAge(maxAge).build().toString();
    }

    private void enforceRateLimit(String key, int maxRequests) {
        long windowMs = 15 * 60 * 1000L;
        if (!rateLimitService.isAllowed(key, maxRequests, windowMs)) {
            long waitSec = Math.max(1, rateLimitService.retryAfterSeconds(key, windowMs));
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Please try again in " + waitSec + " seconds."
            );
        }
    }

    private String getIp(HttpServletRequest req) {
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "local";
    }
}
