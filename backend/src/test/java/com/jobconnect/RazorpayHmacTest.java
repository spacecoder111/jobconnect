package com.jobconnect;

import com.jobconnect.service.RazorpayService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayHmacTest {

    @Test
    void hmacSha256ProducesDeterministicSignature() {
        RazorpayService svc = new RazorpayService(null, null, null, null, null, null, null, null);
        String sig1 = svc.hmacSha256Hex("order_123|pay_456", "test_secret");
        String sig2 = svc.hmacSha256Hex("order_123|pay_456", "test_secret");
        String sigDiff = svc.hmacSha256Hex("order_123|pay_789", "test_secret");

        assertEquals(64, sig1.length());
        assertEquals(sig1, sig2);
        assertNotEquals(sig1, sigDiff);
    }
}
