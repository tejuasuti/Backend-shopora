package com.shopora.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank String email,
            @NotBlank String password
    ) {
        public LoginRequest {
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            String phone,
            @NotBlank String password
    ) {
        public RegisterRequest {
            name = name == null ? null : name.trim();
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {
        public ForgotPasswordRequest {
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    public record ResendOtpRequest(
            @NotBlank @Email String email
    ) {
        public ResendOtpRequest {
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    public record VerifyOtpRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits") String otp
    ) {
        public VerifyOtpRequest {
            email = email == null ? null : email.trim().toLowerCase();
            otp = otp == null ? null : otp.trim();
        }
    }

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank String resetToken,
            @NotBlank String newPassword,
            @NotBlank String confirmPassword
    ) {
        public ResetPasswordRequest {
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    public record UserSummary(
            String id,
            String name,
            String email,
            String phone
    ) {}

    public record AuthResponse(
            boolean success,
            String token,
            UserSummary user,
            String message
    ) {}
}
