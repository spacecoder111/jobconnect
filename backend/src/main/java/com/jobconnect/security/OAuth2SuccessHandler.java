package com.jobconnect.security;

import com.jobconnect.config.AppProperties;
import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.RefreshToken;
import com.jobconnect.entity.User;
import com.jobconnect.repository.RefreshTokenRepository;
import com.jobconnect.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final AppProperties props;

    public OAuth2SuccessHandler(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            AppProperties props
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.props = props;
    }

    @Override
    @Transactional
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");
        String providerId = oauthUser.getAttribute("sub");

        if (email == null || email.isBlank()) {
            response.sendRedirect(props.frontendUrl() + "/login?error=oauth_no_email");
            return;
        }

        User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User created = new User();
            created.setEmail(email.toLowerCase().trim());
            created.setFullName(name == null || name.isBlank() ? email.split("@")[0] : name.trim());
            created.setAuthProvider(AuthProvider.GOOGLE);
            created.setProviderId(providerId);
            created.setRole(Role.CANDIDATE);
            created.setEmailVerified(true);
            created.setAtsResetDate(LocalDate.now());
            return userRepository.save(created);
        });

        // Link Google account safely if user previously registered via email
        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
        }
        if (user.getProviderId() == null && providerId != null) {
            user.setProviderId(providerId);
        }
        userRepository.save(user);

        String rawRefresh = jwtService.generateOpaqueToken();
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setToken(jwtService.hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()));
        rt.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
        rt.setIpAddress(RateLimitFilter.extractClientIp(request));
        refreshTokenRepository.save(rt);

        ResponseCookie cookie = ResponseCookie.from("jc_refresh_token", rawRefresh)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite(props.cookieSameSite())
                .path("/api/auth")
                .maxAge(Duration.ofMillis(jwtService.getRefreshTokenExpirationMs()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        // Redirect without leaking tokens in the URL; frontend calls /api/auth/refresh
        response.sendRedirect(props.frontendUrl() + "/oauth/callback?status=success");
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
