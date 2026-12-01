package com.shramii.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentSignatureVerifierTest {

    private final PaymentSignatureVerifier verifier = new PaymentSignatureVerifier("test_secret");

    @Test
    void acceptsSignatureCreatedWithSameSecret() {
        String signature = verifier.sign("order_ABC|pay_XYZ");
        assertThat(verifier.isValid("order_ABC", "pay_XYZ", signature)).isTrue();
    }

    @Test
    void rejectsForgedSignature() {
        assertThat(verifier.isValid("order_ABC", "pay_XYZ", "fake-signature-from-browser")).isFalse();
    }

    @Test
    void rejectsSignatureForDifferentPayment() {
        String signature = verifier.sign("order_ABC|pay_OTHER");
        assertThat(verifier.isValid("order_ABC", "pay_XYZ", signature)).isFalse();
    }
}
