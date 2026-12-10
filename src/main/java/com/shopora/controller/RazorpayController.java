package com.shopora.controller;

import com.shopora.service.OrderService;
import com.shopora.service.RazorpayGateway;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayController {
    private final RazorpayGateway gateway;
    private final OrderService orders;

    public RazorpayController(RazorpayGateway gateway, OrderService orders) {
        this.gateway = gateway;
        this.orders = orders;
    }

    @GetMapping("/availability")
    public Map<String, Boolean> availability() {
        return Map.of("available", gateway.enabled());
    }

    @PostMapping("/{id}/resume")
    public Map<String, Object> resume(@PathVariable String id, Authentication authentication) {
        var checkout = orders.razorpayCheckout(id, authentication.getName());
        if (!(checkout.get("gatewayOrderId") instanceof String gatewayOrderId)) return checkout;
        return gateway.capturedPaymentFor(gatewayOrderId)
                .map(payment -> Map.<String, Object>of("order", orders.confirmRazorpayPayment(gatewayOrderId, payment)))
                .orElse(checkout);
    }

    public record CheckoutProof(String razorpay_payment_id, String razorpay_order_id, String razorpay_signature) {}

    @PostMapping("/{id}/verify")
    public Map<String, Object> verify(@PathVariable String id, @RequestBody CheckoutProof proof, Authentication authentication) {
        String orderId = orders.razorpayOrderId(id, authentication.getName());
        if (!orderId.equals(proof.razorpay_order_id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay order does not match.");
        }
        var payment = gateway.verifyCheckout(orderId, proof.razorpay_payment_id(), proof.razorpay_signature());
        if (!proof.razorpay_payment_id().equals(payment.path("id").asText())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay payment does not match.");
        }
        return Map.of("order", orders.confirmRazorpayPayment(orderId, payment));
    }

    @PostMapping(value = "/webhook", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void webhook(@RequestBody byte[] body, @RequestHeader(name = "X-Razorpay-Signature", required = false) String signature) {
        var event = gateway.verifyWebhook(body, signature);
        if ("payment.captured".equals(event.path("event").asText())) {
            var payment = event.path("payload").path("payment").path("entity");
            orders.confirmRazorpayPayment(payment.path("order_id").asText(), payment);
        }
    }
}
