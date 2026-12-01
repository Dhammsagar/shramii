package com.shramii.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Razorpay signature = HMAC_SHA256(razorpay_order_id + "|" + razorpay_payment_id, key_secret).
 * Only the backend knows the secret, so the browser cannot fake a valid signature.
 */
@Component
public class PaymentSignatureVerifier {

    private final byte[] secret;

    public PaymentSignatureVerifier(@Value("${app.razorpay.key-secret}") String keySecret) {
        this.secret = keySecret.getBytes(StandardCharsets.UTF_8);
    }

    public boolean isValid(String razorpayOrderId, String razorpayPaymentId, String signature) {
        String expected = sign(razorpayOrderId + "|" + razorpayPaymentId);
        // constant-time comparison prevents timing attacks
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 not available", e);
        }
    }
}
