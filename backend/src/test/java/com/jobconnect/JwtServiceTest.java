package com.jobconnect;

import com.jobconnect.config.AppProperties;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.User;
import com.jobconnect.security.JwtService;
import com.jobconnect.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void accessTokenRoundTripAndHashing() {
        AppProperties props = new AppProperties(
                "http://localhost:5173",
                "http://localhost:5173",
                false,
                "Lax",
                "test-pepper-value-1234567890",
                new AppProperties.Jwt("this-is-a-very-strong-test-secret-key-at-least-64-bytes-long-1234567890", 900_000L, 2_592_000_000L),
                null, null, null, null, null, null
        );
        JwtService jwtService = new JwtService(props);

        User user = new User();
        user.setId(42L);
        user.setEmail("dev@jobconnect.app");
        user.setRole(Role.CANDIDATE);
        user.setPlanType(PlanType.PRO_MONTHLY);

        String token = jwtService.generateAccessToken(user);
        assertTrue(jwtService.isTokenValid(token));

        UserPrincipal principal = jwtService.extractPrincipal(token);
        assertEquals(42L, principal.getId());
        assertEquals("dev@jobconnect.app", principal.getEmail());
        assertEquals(Role.CANDIDATE, principal.getRole());
        assertEquals(PlanType.PRO_MONTHLY, principal.getEffectivePlan());

        String otp = jwtService.generateNumericOtp(6);
        assertTrue(otp.matches("^\\d{6}$"));
        assertNotEquals(otp, jwtService.hashToken(otp));
        assertEquals(jwtService.hashToken(otp), jwtService.hashToken(otp));
    }
}
