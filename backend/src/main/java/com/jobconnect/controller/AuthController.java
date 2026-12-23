package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.AuthDtos.*;
import com.jobconnect.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.okMessage("Account created! Please enter the 6-digit OTP sent to " + req.email()));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest req,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully", authService.verifyEmail(req, request, response)));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resendOtp(@Valid @RequestBody ResendOtpRequest req) {
        authService.resendOtp(req);
        return ResponseEntity.ok(ApiResponse.okMessage("If an unverified account exists for that email, a new OTP has been sent."));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Signed in successfully", authService.login(req, request, response)));
    }

    @PostMapping("/oauth/exchange")
    public ResponseEntity<ApiResponse<AuthResponse>> exchangeOAuthCode(
            @Valid @RequestBody OAuthExchangeRequest req,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Signed in with Google", authService.exchangeOAuthCode(req.code(), request, response)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest request, HttpServletResponse response) {
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", authService.refresh(request, response)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ResponseEntity.ok(ApiResponse.okMessage("Logged out successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req);
        return ResponseEntity.ok(ApiResponse.okMessage("If an account exists with that email, a password reset link has been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.ok(ApiResponse.okMessage("Password updated successfully. Please sign in with your new password."));
    }

    @GetMapping("/oauth-status")
    public ResponseEntity<ApiResponse<OAuthStatusResponse>> oauthStatus() {
        return ResponseEntity.ok(ApiResponse.ok(new OAuthStatusResponse(authService.isGoogleOAuthEnabled())));
    }
}
