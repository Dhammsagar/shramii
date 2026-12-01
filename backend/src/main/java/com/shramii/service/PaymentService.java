package com.shramii.service;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.shramii.dto.CreatePaymentResponse;
import com.shramii.dto.OrderResponse;
import com.shramii.dto.VerifyPaymentRequest;
import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.OrderStatus;
import com.shramii.entity.Payment;
import com.shramii.entity.PaymentStatus;
import com.shramii.exception.ApiException;
import com.shramii.repository.PaymentRepository;
import com.shramii.security.AuthUser;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final String CURRENCY = "INR";

    private final OrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentSignatureVerifier signatureVerifier;
    private final String keyId;
    private final String keySecret;

    public PaymentService(OrderService orderService, PaymentRepository paymentRepository,
                          PaymentSignatureVerifier signatureVerifier,
                          @Value("${app.razorpay.key-id}") String keyId,
                          @Value("${app.razorpay.key-secret}") String keySecret) {
        this.orderService = orderService;
        this.paymentRepository = paymentRepository;
        this.signatureVerifier = signatureVerifier;
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    /** Step 1: backend creates a Razorpay order. The amount comes from OUR database, not the browser. */
    @Transactional
    public CreatePaymentResponse createPaymentOrder(AuthUser customer, Long orderId) {
        DeliveryOrder order = orderService.getOwnedOrder(customer, orderId);
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new ApiException(HttpStatus.CONFLICT, "Order is already paid");
        }
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject request = new JSONObject()
                    .put("amount", order.getAmountPaise())
                    .put("currency", CURRENCY)
                    .put("receipt", "order_" + order.getId());
            com.razorpay.Order razorpayOrder = client.orders.create(request);
            String razorpayOrderId = razorpayOrder.get("id");
            paymentRepository.save(new Payment(order, razorpayOrderId, order.getAmountPaise()));
            return new CreatePaymentResponse(razorpayOrderId, order.getAmountPaise(), CURRENCY, keyId);
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway is not reachable. Try again.");
        }
    }

    /**
     * Step 2: browser sends Razorpay's response; backend verifies the signature.
     * Idempotent: calling it twice for the same payment does not process it twice.
     * noRollbackFor keeps the FAILED status when we reject a bad signature.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public OrderResponse verifyPayment(AuthUser customer, VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByRazorpayOrderId(request.razorpayOrderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        DeliveryOrder order = payment.getOrder();
        if (!order.isOwnedBy(customer.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only pay for your own orders");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return OrderResponse.from(order); // already processed -> return same result
        }

        if (!signatureVerifier.isValid(request.razorpayOrderId(), request.razorpayPaymentId(),
                request.razorpaySignature())) {
            payment.markFailed();
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment verification failed");
        }

        payment.markSuccess(request.razorpayPaymentId());
        order.moveTo(OrderStatus.PAID);
        return OrderResponse.from(order);
    }
}
