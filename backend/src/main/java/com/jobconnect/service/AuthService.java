package com.jobconnect.service;

import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.AuthDtos.*;
import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Enums.TokenType;
import com.jobconnect.entity.RefreshToken;
import com.jobconnect.entity.User;
import com.jobconnect.entity.VerificationToken;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.CompanyRepository;
import com.jobconnect.repository.RefreshTokenRepository;
import com.jobconnect.repository.UserRepository;
import com.jobconnect.repository.VerificationTokenRepository;
import com.jobconnect.security.JwtService;
import com.jobconnect.security.RateLimitFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class AuthService {

    public static final String REFRESH_COOKIE_NAME = "jc_refresh_token";
    private static final int OTP_EXP_MINUTES = 10;
    private static final int RESET_EXP_MINUTES = 30;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final UserMapper userMapper;
    private final AppProperties props;

    public AuthService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            VerificationTokenRepository verificationTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailService emailService,
            UserMapper userMapper,
            AppProperties props
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.userMapper = userMapper;
        this.props = props;
    }

    @Transactional
    public void register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw ApiException.forbidden("Cannot self-register as an administrator");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setRole(req.role());
        user.setEmailVerified(false);
        user.setAtsResetDate(LocalDate.now());
        user = userRepository.save(user);

        if (req.role() == Role.RECRUITER) {
            Company company = new Company();
            company.setRecruiter(user);
            company.setName(req.companyName() != null && !req.companyName().isBlank()
                    ? req.companyName().trim() : user.getFullName() + " Hiring");
            company.setVerified(false);
            companyRepository.save(company);
        }

        issueAndSendOtp(user);
    }

    @Transactional
    public AuthResponse verifyEmail(VerifyEmailRequest req, HttpServletRequest request, HttpServletResponse response) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.badRequest("Invalid verification request"));

        if (user.isEmailVerified()) {
            return issueSession(user, request, response);
        }

        VerificationToken token = verificationTokenRepository
                .findTopByUserAndTypeAndUsedFalseOrderByCreatedAtDesc(user, TokenType.EMAIL_OTP)
                .orElseThrow(() -> ApiException.badRequest("No active OTP found. Please request a new code."));

        if (token.getExpiresAt().isBefore(Instant.now())) {
            token.setUsed(true);
            verificationTokenRepository.save(token);
            throw ApiException.badRequest("OTP has expired. Please request a new code.");
        }

        if (token.getAttempts() >= MAX_OTP_ATTEMPTS) {
            token.setUsed(true);
            verificationTokenRepository.save(token);
            throw ApiException.badRequest("Too many incorrect attempts. Please request a new OTP.");
        }

        String candidateHash = jwtService.hashToken(req.otp().trim());
        boolean matches = MessageDigest.isEqual(
                candidateHash.getBytes(StandardCharsets.UTF_8),
                token.getTokenHash().getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            token.setAttempts(token.getAttempts() + 1);
            verificationTokenRepository.save(token);
            int left = Math.max(0, MAX_OTP_ATTEMPTS - token.getAttempts());
            throw ApiException.badRequest("Invalid OTP code. " + left + " attempt(s) remaining.");
        }

        token.setUsed(true);
        verificationTokenRepository.save(token);

        user.setEmailVerified(true);
        userRepository.save(user);

        return issueSession(user, request, response);
    }

    @Transactional
    public void resendOtp(ResendOtpRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        // Always return success message to prevent email enumeration
        if (user == null || user.isEmailVerified()) {
            return;
        }
        issueAndSendOtp(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!user.isEnabled()) {
            throw ApiException.forbidden("Your account has been suspended. Please contact support.");
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        if (!user.isEmailVerified()) {
            issueAndSendOtp(user);
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address first. A new 6-digit OTP has been sent to " + email);
        }

        return issueSession(user, request, response);
    }

    @Transactional
    public AuthResponse exchangeOAuthCode(String rawCode, HttpServletRequest request, HttpServletResponse response) {
        if (rawCode == null || rawCode.isBlank()) {
            throw ApiException.unauthorized("Missing OAuth exchange code");
        }
        String hash = jwtService.hashToken(rawCode.trim());
        VerificationToken vt = verificationTokenRepository
                .findByTokenHashAndTypeAndUsedFalse(hash, TokenType.OAUTH_EXCHANGE)
                .orElseThrow(() -> ApiException.unauthorized("Invalid or already-used OAuth login code"));

        if (vt.getExpiresAt().isBefore(Instant.now())) {
            vt.setUsed(true);
            verificationTokenRepository.save(vt);
            throw ApiException.unauthorized("OAuth login code expired. Please sign in again.");
        }

        vt.setUsed(true);
        verificationTokenRepository.save(vt);

        User user = vt.getUser();
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Your account has been suspended. Please contact support.");
        }
        return issueSession(user, request, response);
    }

    @Transactional
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawCookie = extractRefreshCookie(request);
        if (rawCookie == null || rawCookie.isBlank()) {
            throw ApiException.unauthorized("Refresh token missing");
        }

        String hash = jwtService.hashToken(rawCookie);
        RefreshToken existing = refreshTokenRepository.findByToken(hash)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        User user = existing.getUser();

        // Reuse detection: if a revoked token is presented, revoke all user sessions immediately
        if (existing.isRevoked()) {
            refreshTokenRepository.revokeAllByUser(user);
            clearRefreshCookie(response);
            throw ApiException.unauthorized("Session compromised or expired. Please sign in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now()) || !user.isEnabled()) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            clearRefreshCookie(response);
            throw ApiException.unauthorized("Session expired. Please sign in again.");
        }

        // Rotate refresh token
        String newRawRefresh = jwtService.generateOpaqueToken();
        String newHash = jwtService.hashToken(newRawRefresh);

        existing.setRevoked(true);
        existing.setReplacedBy(newHash);
        refreshTokenRepository.save(existing);

        RefreshToken replacement = new RefreshToken();
        replacement.setUser(user);
        replacement.setToken(newHash);
        replacement.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()));
        replacement.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
        replacement.setIpAddress(RateLimitFilter.extractClientIp(request));
        refreshTokenRepository.save(replacement);

        setRefreshCookie(response, newRawRefresh);
        String accessToken = jwtService.generateAccessToken(user);
        Company company = user.getRole() == Role.RECRUITER
                ? companyRepository.findByRecruiterId(user.getId()).orElse(null) : null;
        return new AuthResponse(accessToken, jwtService.getAccessTokenExpirationSeconds(), userMapper.toUserResponse(user, company));
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String rawCookie = extractRefreshCookie(request);
        if (rawCookie != null && !rawCookie.isBlank()) {
            String hash = jwtService.hashToken(rawCookie);
            refreshTokenRepository.findByToken(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        }
        clearRefreshCookie(response);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        // Prevent account enumeration
        if (user == null || !user.isEnabled()) {
            return;
        }
        verificationTokenRepository.invalidateActiveTokens(user, TokenType.PASSWORD_RESET);

        String rawToken = jwtService.generateOpaqueToken();
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setTokenHash(jwtService.hashToken(rawToken));
        vt.setType(TokenType.PASSWORD_RESET);
        vt.setExpiresAt(Instant.now().plus(Duration.ofMinutes(RESET_EXP_MINUTES)));
        verificationTokenRepository.save(vt);

        emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), rawToken);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        String hash = jwtService.hashToken(req.token().trim());
        VerificationToken vt = verificationTokenRepository
                .findByTokenHashAndTypeAndUsedFalse(hash, TokenType.PASSWORD_RESET)
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired password reset link"));

        if (vt.getExpiresAt().isBefore(Instant.now())) {
            vt.setUsed(true);
            verificationTokenRepository.save(vt);
            throw ApiException.badRequest("Password reset link has expired. Please request a new one.");
        }

        User user = vt.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setEmailVerified(true);
        userRepository.save(user);

        vt.setUsed(true);
        verificationTokenRepository.save(vt);

        // Revoke all existing refresh tokens on password reset
        refreshTokenRepository.revokeAllByUser(user);
    }

    public boolean isGoogleOAuthEnabled() {
        String id = props.oauth2().google().clientId();
        String secret = props.oauth2().google().clientSecret();
        return id != null && !id.isBlank() && secret != null && !secret.isBlank();
    }

    private void issueAndSendOtp(User user) {
        verificationTokenRepository.invalidateActiveTokens(user, TokenType.EMAIL_OTP);
        String otp = jwtService.generateNumericOtp(6);
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setTokenHash(jwtService.hashToken(otp));
        vt.setType(TokenType.EMAIL_OTP);
        vt.setExpiresAt(Instant.now().plus(Duration.ofMinutes(OTP_EXP_MINUTES)));
        verificationTokenRepository.save(vt);

        emailService.sendOtpEmail(user.getEmail(), user.getFullName(), otp);
    }

    private AuthResponse issueSession(User user, HttpServletRequest request, HttpServletResponse response) {
        String rawRefresh = jwtService.generateOpaqueToken();
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setToken(jwtService.hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()));
        rt.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
        rt.setIpAddress(RateLimitFilter.extractClientIp(request));
        refreshTokenRepository.save(rt);

        setRefreshCookie(response, rawRefresh);
        String accessToken = jwtService.generateAccessToken(user);
        Company company = user.getRole() == Role.RECRUITER
                ? companyRepository.findByRecruiterId(user.getId()).orElse(null) : null;
        return new AuthResponse(accessToken, jwtService.getAccessTokenExpirationSeconds(), userMapper.toUserResponse(user, company));
    }

    private void setRefreshCookie(HttpServletResponse response, String rawToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawToken)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite(props.cookieSameSite())
                .path("/api/auth")
                .maxAge(Duration.ofMillis(jwtService.getRefreshTokenExpirationMs()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite(props.cookieSameSite())
                .path("/api/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (REFRESH_COOKIE_NAME.equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
