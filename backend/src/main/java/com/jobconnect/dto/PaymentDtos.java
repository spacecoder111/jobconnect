package com.jobconnect.dto;

import com.jobconnect.entity.Enums.PaymentStatus;
import com.jobconnect.entity.Enums.PlanType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record PlanInfo(
            PlanType code,
            String name,
            int amountPaise,
            int priceInr,
            int durationDays,
            String billingLabel,
            List<String> features,
            boolean popular
    ) {}

    public record CreateOrderRequest(
            @NotNull PlanType planCode
    ) {}

    public record CreateOrderResponse(
            String orderId,
            int amountPaise,
            String currency,
            String razorpayKeyId,
            PlanType planCode,
            String planName,
            String receiptNumber,
            String userName,
            String userEmail,
            String userPhone
    ) {}

    public record VerifyPaymentRequest(
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature
    ) {}

    public record PaymentResponse(
            Long id,
            PlanType planCode,
            String razorpayOrderId,
            String razorpayPaymentId,
            int amountPaise,
            int amountInr,
            String currency,
            PaymentStatus status,
            String receiptNumber,
            String failureReason,
            Instant createdAt,
            Instant paidAt
    ) {}
}
