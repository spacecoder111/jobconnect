package com.jobconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.PaymentDtos.*;
import com.jobconnect.entity.Enums.PaymentStatus;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Payment;
import com.jobconnect.entity.User;
import com.jobconnect.entity.WebhookEvent;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.PaymentRepository;
import com.jobconnect.repository.UserRepository;
import com.jobconnect.repository.WebhookEventRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class RazorpayService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayService.class);

    private final AppProperties props;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final WebhookEventRepository webhookEventRepository;
    private final EmailService emailService;
    private final PdfService pdfService;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    public RazorpayService(
            AppProperties props,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            WebhookEventRepository webhookEventRepository,
            EmailService emailService,
            PdfService pdfService,
            UserMapper userMapper,
            ObjectMapper objectMapper
    ) {
        this.props = props;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.emailService = emailService;
        this.pdfService = pdfService;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    public List<PlanInfo> getAvailablePlans() {
        return List.of(
                new PlanInfo(
                        PlanType.FREE,
                        "Free Starter",
                        0, 0, 0, "Forever free",
                        List.of(
                                "Unlimited job browsing & applications",
                                "1 saved resume in Resume Builder",
                                "3 ATS Resume Scans per month",
                                "Standard PDF resume download"
                        ),
                        false
                ),
                new PlanInfo(
                        PlanType.PRO_MONTHLY,
                        "Pro Monthly",
                        props.razorpay().proMonthlyAmountPaise(),
                        props.razorpay().proMonthlyAmountPaise() / 100,
                        30, "per month",
                        List.of(
                                "Unlimited ATS Resume Scans & reports",
                                "Unlimited AI bullet rewrites & cover letters",
                                "Priority Verified Pro Applicant badge",
                                "Up to 20 resume versions",
                                "Watermark-free ATS PDF exports"
                        ),
                        false
                ),
                new PlanInfo(
                        PlanType.PRO_PASS_90D,
                        "Pro Pass (90 Days)",
                        props.razorpay().proPass90dAmountPaise(),
                        props.razorpay().proPass90dAmountPaise() / 100,
                        90, "one-time / 90 days",
                        List.of(
                                "Everything in Pro Monthly — save 33%",
                                "90 days full unlimited AI & ATS access",
                                "Verified Pro Applicant badge to recruiters",
                                "AI interview question generator",
                                "GST-ready downloadable PDF invoice"
                        ),
                        true
                )
        );
    }

    @Transactional
    public CreateOrderResponse createOrder(Long userId, CreateOrderRequest req) {
        if (req.planCode() == PlanType.FREE) {
            throw ApiException.badRequest("Please select a paid Pro plan");
        }
        String keyId = props.razorpay().keyId();
        String keySecret = props.razorpay().keySecret();
        if (isBlank(keyId) || isBlank(keySecret)) {
            throw ApiException.serviceUnavailable(
                    "Razorpay is not configured yet. Please set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in .env."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        int amountPaise = req.planCode() == PlanType.PRO_PASS_90D
                ? props.razorpay().proPass90dAmountPaise()
                : props.razorpay().proMonthlyAmountPaise();
        String currency = isBlank(props.razorpay().currency()) ? "INR" : props.razorpay().currency();
        String receipt = "JC-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        try {
            RazorpayClient client = new RazorpayClient(keyId.trim(), keySecret.trim());
            JSONObject orderReq = new JSONObject();
            orderReq.put("amount", amountPaise);
            orderReq.put("currency", currency);
            orderReq.put("receipt", receipt);
            JSONObject notes = new JSONObject();
            notes.put("userId", String.valueOf(user.getId()));
            notes.put("planCode", req.planCode().name());
            notes.put("email", user.getEmail());
            orderReq.put("notes", notes);

            Order order = client.orders.create(orderReq);
            String orderId = order.get("id");

            Payment payment = new Payment();
            payment.setUser(user);
            payment.setPlanCode(req.planCode());
            payment.setRazorpayOrderId(orderId);
            payment.setAmountPaise(amountPaise);
            payment.setCurrency(currency);
            payment.setStatus(PaymentStatus.CREATED);
            payment.setReceiptNumber(receipt);
            paymentRepository.save(payment);

            String planName = req.planCode() == PlanType.PRO_PASS_90D ? "JobConnect Pro Pass (90 Days)" : "JobConnect Pro Monthly";
            return new CreateOrderResponse(
                    orderId, amountPaise, currency, keyId.trim(),
                    req.planCode(), planName, receipt,
                    user.getFullName(), user.getEmail(), user.getPhone()
            );
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw ApiException.serviceUnavailable("Failed to create Razorpay order. Verify your Razorpay API credentials.");
        }
    }

    @Transactional
    public PaymentResponse verifyPayment(Long userId, VerifyPaymentRequest req) {
        String keySecret = props.razorpay().keySecret();
        if (isBlank(keySecret)) {
            throw ApiException.serviceUnavailable("Razorpay secret is not configured");
        }

        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(req.razorpayOrderId().trim())
                .orElseThrow(() -> ApiException.notFound("Payment order not found"));

        if (!payment.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("This payment order does not belong to your account");
        }

        // Verify cryptographic HMAC-SHA256 signature
        String payload = req.razorpayOrderId().trim() + "|" + req.razorpayPaymentId().trim();
        String expectedSignature = hmacSha256Hex(payload, keySecret.trim());
        if (!constantTimeEquals(expectedSignature, req.razorpaySignature().trim())) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("HMAC signature mismatch");
            paymentRepository.save(payment);
            throw ApiException.badRequest("Payment signature verification failed. Transaction rejected.");
        }

        // Idempotent capture (webhook may have already captured it)
        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            captureAndUpgrade(payment, req.razorpayPaymentId().trim(), req.razorpaySignature().trim());
        }

        return userMapper.toPaymentResponse(payment);
    }

    @Transactional
    public void handleWebhook(String rawBody, String signatureHeader, String eventIdHeader) {
        String webhookSecret = props.razorpay().webhookSecret();
        if (isBlank(webhookSecret)) {
            log.warn("Received Razorpay webhook but RAZORPAY_WEBHOOK_SECRET is not configured");
            throw ApiException.serviceUnavailable("Webhook secret not configured");
        }
        if (isBlank(signatureHeader)) {
            throw ApiException.badRequest("Missing X-Razorpay-Signature header");
        }

        String expected = hmacSha256Hex(rawBody, webhookSecret.trim());
        if (!constantTimeEquals(expected, signatureHeader.trim())) {
            throw ApiException.unauthorized("Invalid Razorpay webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String eventType = root.path("event").asText("unknown");
            String eventId = !isBlank(eventIdHeader)
                    ? eventIdHeader.trim()
                    : sha256Hex(rawBody);

            // Idempotency guard
            if (webhookEventRepository.existsByEventId(eventId)) {
                log.info("Skipping duplicate Razorpay webhook eventId={}", eventId);
                return;
            }

            WebhookEvent eventLog = new WebhookEvent();
            eventLog.setEventId(eventId);
            eventLog.setEventType(eventType);
            eventLog.setPayload(rawBody);
            webhookEventRepository.save(eventLog);

            JsonNode entity = root.path("payload").path("payment").path("entity");
            String orderId = entity.path("order_id").asText("");
            String paymentId = entity.path("id").asText("");

            if (orderId.isBlank()) {
                log.info("Webhook event {} without order_id ignored", eventType);
                return;
            }

            Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(orderId).orElse(null);
            if (payment == null) {
                log.warn("Webhook received for unknown order_id={}", orderId);
                return;
            }

            if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)) {
                if (payment.getStatus() != PaymentStatus.CAPTURED) {
                    captureAndUpgrade(payment, paymentId, signatureHeader.trim());
                }
            } else if ("payment.failed".equals(eventType)) {
                if (payment.getStatus() == PaymentStatus.CREATED) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setRazorpayPaymentId(paymentId);
                    payment.setFailureReason(truncate(entity.path("error_description").asText("Payment failed"), 250));
                    paymentRepository.save(payment);
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing Razorpay webhook", e);
            throw ApiException.badRequest("Invalid webhook payload");
        }
    }

    public List<PaymentResponse> getPaymentHistory(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(userMapper::toPaymentResponse)
                .toList();
    }

    public byte[] downloadInvoicePdf(Long userId, Long paymentId) {
        Payment payment = paymentRepository.findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));
        return pdfService.generateInvoicePdf(payment, payment.getUser());
    }

    private void captureAndUpgrade(Payment payment, String paymentId, String signature) {
        payment.setRazorpayPaymentId(paymentId);
        payment.setRazorpaySignature(signature);
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setPaidAt(Instant.now());
        paymentRepository.save(payment);

        User user = payment.getUser();
        Instant base = (user.isActivePro() && user.getPlanExpiresAt() != null && user.getPlanExpiresAt().isAfter(Instant.now()))
                ? user.getPlanExpiresAt()
                : Instant.now();
        user.setPlanType(payment.getPlanCode());
        user.setPlanExpiresAt(base.plus(payment.getPlanCode().getDurationDays(), ChronoUnit.DAYS));
        userRepository.save(user);

        emailService.sendPaymentReceiptEmail(user.getEmail(), user.getFullName(), payment);
        log.info("Upgraded user {} to {} until {}", user.getId(), user.getPlanType(), user.getPlanExpiresAt());
    }

    public String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 computation failed", e);
        }
    }

    private String sha256Hex(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
