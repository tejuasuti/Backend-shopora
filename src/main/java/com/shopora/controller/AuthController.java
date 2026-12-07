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

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    public AuthController(AuthService authService, RateLimitService rateLimitService) {
        this.authService = authService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        enforceRateLimit("login:" + getIp(httpReq), 20);
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest httpReq) {
        enforceRateLimit("register:" + getIp(httpReq), 10);
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("forgot:" + getIp(httpReq), 10);
        return ResponseEntity.ok(authService.forgotPassword(req));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, Object>> resendOtp(
            @Valid @RequestBody ResendOtpRequest req,
            HttpServletRequest httpReq
    ) {
        enforceRateLimit("resend:" + getIp(httpReq), 10);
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

    private void enforceRateLimit(String key, int maxRequests) {
        long windowMs = 15 * 60 * 1000L;
        if (!rateLimitService.isAllowed(key, maxRequests, windowMs)) {
            long waitSec = rateLimitService.retryAfterSeconds(key, windowMs);
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Please try again in " + waitSec + " seconds."
            );
        }
    }

    private String getIp(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        if (fwd != null && !fwd.isBlank()) return fwd.split(",")[0].trim();
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "local";
    }
}
