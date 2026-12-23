package com.jobconnect.security;

import com.jobconnect.config.AppProperties;
import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Enums.TokenType;
import com.jobconnect.entity.User;
import com.jobconnect.entity.VerificationToken;
import com.jobconnect.repository.UserRepository;
import com.jobconnect.repository.VerificationTokenRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    private static final int EXCHANGE_CODE_EXP_MINUTES = 2;

    private final UserRepository userRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final JwtService jwtService;
    private final AppProperties props;

    public OAuth2SuccessHandler(
            UserRepository userRepository,
            VerificationTokenRepository verificationTokenRepository,
            JwtService jwtService,
            AppProperties props
    ) {
        this.userRepository = userRepository;
        this.verificationTokenRepository = verificationTokenRepository;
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

        // Issue a short-lived, single-use exchange code (no JWT or cookie domain mismatch).
        // Frontend exchanges this code via same-origin /api/auth/oauth/exchange to receive
        // a first-party HttpOnly refresh cookie + in-memory JWT access token.
        verificationTokenRepository.invalidateActiveTokens(user, TokenType.OAUTH_EXCHANGE);
        String rawCode = jwtService.generateOpaqueToken();
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setTokenHash(jwtService.hashToken(rawCode));
        vt.setType(TokenType.OAUTH_EXCHANGE);
        vt.setExpiresAt(Instant.now().plus(Duration.ofMinutes(EXCHANGE_CODE_EXP_MINUTES)));
        verificationTokenRepository.save(vt);

        response.sendRedirect(props.frontendUrl() + "/oauth/callback?code=" + rawCode);
    }
}
