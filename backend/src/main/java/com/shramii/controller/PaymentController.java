package com.shramii.controller;

import com.shramii.dto.CreatePaymentRequest;
import com.shramii.dto.CreatePaymentResponse;
import com.shramii.dto.OrderResponse;
import com.shramii.dto.VerifyPaymentRequest;
import com.shramii.security.AuthUser;
import com.shramii.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasRole('CUSTOMER')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-order")
    public CreatePaymentResponse createOrder(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.createPaymentOrder(user, request.orderId());
    }

    @PostMapping("/verify")
    public OrderResponse verify(@AuthenticationPrincipal AuthUser user,
                                @Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verifyPayment(user, request);
    }
}
