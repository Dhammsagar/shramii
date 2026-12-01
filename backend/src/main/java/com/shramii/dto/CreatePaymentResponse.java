package com.shramii.dto;

/** keyId is the PUBLIC Razorpay key id. The secret never leaves the backend. */
public record CreatePaymentResponse(String razorpayOrderId, long amount, String currency, String keyId) {
}
