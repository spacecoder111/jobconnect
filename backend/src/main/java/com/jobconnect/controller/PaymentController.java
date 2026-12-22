package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.PaymentDtos.*;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.service.RazorpayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final RazorpayService razorpayService;

    public PaymentController(RazorpayService razorpayService) {
        this.razorpayService = razorpayService;
    }

    @GetMapping("/plans")
    public ResponseEntity<ApiResponse<List<PlanInfo>>> plans() {
        return ResponseEntity.ok(ApiResponse.ok(razorpayService.getAvailablePlans()));
    }

    @PostMapping("/create-order")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(@Valid @RequestBody CreateOrderRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Order created", razorpayService.createOrder(SecurityUtils.getCurrentUserId(), req)));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<PaymentResponse>> verify(@Valid @RequestBody VerifyPaymentRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Payment verified! Welcome to JobConnect Pro.", razorpayService.verifyPayment(SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> history() {
        return ResponseEntity.ok(ApiResponse.ok(razorpayService.getPaymentHistory(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/{paymentId}/invoice")
    public ResponseEntity<byte[]> downloadInvoice(@PathVariable Long paymentId) {
        byte[] pdf = razorpayService.downloadInvoicePdf(SecurityUtils.getCurrentUserId(), paymentId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"JobConnect-Invoice-" + paymentId + ".pdf\"")
                .body(pdf);
    }
}
