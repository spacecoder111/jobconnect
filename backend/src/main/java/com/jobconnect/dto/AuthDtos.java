package com.jobconnect.dto;

import com.jobconnect.entity.Enums.Role;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please provide a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,72}$",
                    message = "Password must be 8+ chars with uppercase, lowercase, digit, and special character"
            )
            String password,

            @Size(max = 25)
            String phone,

            @NotNull(message = "Role is required")
            Role role,

            @Size(max = 180)
            String companyName
    ) {}

    public record VerifyEmailRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code") String otp
    ) {}

    public record ResendOtpRequest(
            @NotBlank @Email String email
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,72}$",
                    message = "Password must be 8+ chars with uppercase, lowercase, digit, and special character"
            )
            String newPassword
    ) {}

    public record AuthResponse(
            String accessToken,
            long expiresInSeconds,
            UserDtos.UserResponse user
    ) {}

    public record OAuthExchangeRequest(
            @NotBlank String code
    ) {}

    public record OAuthStatusResponse(boolean googleEnabled) {}
}
