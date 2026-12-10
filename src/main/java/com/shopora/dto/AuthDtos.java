package com.shopora.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(max = 72) String password,
            boolean rememberMe
    ) {
        public LoginRequest {
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = "[+0-9][0-9 ()-]{6,24}") String phone,
            @NotBlank @Size(max = 72) String password
    ) {
        public RegisterRequest {
            name = name == null ? null : name.trim();
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record ForgotPasswordRequest(
            @NotBlank @Email @Size(max = 190) String email
    ) {
        public ForgotPasswordRequest {
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record ResendOtpRequest(
            @NotBlank @Email @Size(max = 190) String email
    ) {
        public ResendOtpRequest {
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record VerifyOtpRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits") String otp
    ) {
        public VerifyOtpRequest {
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
            otp = otp == null ? null : otp.trim();
        }
    }

    public record ResetPasswordRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = "[a-f0-9]{64}") String resetToken,
            @NotBlank String newPassword,
            @NotBlank String confirmPassword
    ) {
        public ResetPasswordRequest {
            email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record ContactUpdate(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Pattern(regexp = "[+0-9][0-9 ()-]{6,24}") String phone
    ) {}

    public record PasswordChangeRequest(
            @NotBlank @Size(max = 72) String currentPassword,
            @NotBlank @Size(max = 72) String newPassword,
            @NotBlank @Size(max = 72) String confirmPassword
    ) {}

    public record UserSummary(
            String id,
            String name,
            String email,
            String phone,
            String role
    ) {}

    public record AuthResponse(
            boolean success,
            String token,
            UserSummary user,
            String message
    ) {}
}
