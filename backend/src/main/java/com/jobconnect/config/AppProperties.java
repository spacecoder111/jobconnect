package com.jobconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl,
        String corsAllowedOrigins,
        boolean cookieSecure,
        String cookieSameSite,
        String tokenPepper,
        Jwt jwt,
        Mail mail,
        OAuth2 oauth2,
        Razorpay razorpay,
        Storage storage,
        Llm llm,
        Limits limits
) {
    public record Jwt(String secret, long accessTokenExpirationMs, long refreshTokenExpirationMs) {}
    public record Mail(String from, String fromName) {}
    public record OAuth2(Google google) {
        public record Google(String clientId, String clientSecret, String redirectUri) {}
    }
    public record Razorpay(
            String keyId,
            String keySecret,
            String webhookSecret,
            String currency,
            int proMonthlyAmountPaise,
            int proPass90dAmountPaise
    ) {}
    public record Storage(String provider, String localDir, S3 s3) {
        public record S3(String bucket, String region, String endpoint, String accessKey, String secretKey) {}
    }
    public record Llm(
            String geminiApiKey,
            String geminiModel,
            String openaiApiKey,
            String openaiBaseUrl,
            String openaiModel
    ) {}
    public record Limits(int freeMonthlyAtsScans, int freeMaxResumes, int proMaxResumes) {}

    public List<String> allowedOriginList() {
        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank()) {
            return List.of(frontendUrl);
        }
        return java.util.Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
