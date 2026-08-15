package com.example.studentmarketplace.controller;

import com.example.studentmarketplace.dto.OrderSummaryResponse;
import com.example.studentmarketplace.dto.PaymentOrderRequest;
import com.example.studentmarketplace.dto.PaymentOrderResponse;
import com.example.studentmarketplace.dto.PaymentVerifyRequest;
import com.example.studentmarketplace.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<PaymentOrderResponse> createOrder(
            @Valid @RequestBody PaymentOrderRequest request,
            Authentication authentication) {
        String buyerId = (String) authentication.getPrincipal();
        PaymentOrderResponse response = paymentService.createPaymentOrder(request.getProductId(), buyerId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyPayment(
            @Valid @RequestBody PaymentVerifyRequest request,
            Authentication authentication) {
        String buyerId = (String) authentication.getPrincipal();
        Map<String, Object> response = paymentService.verifyPayment(request, buyerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderSummaryResponse>> getMyOrders(Authentication authentication) {
        String buyerId = (String) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.getMyOrders(buyerId));
    }

    @GetMapping("/sales")
    public ResponseEntity<List<OrderSummaryResponse>> getMySales(Authentication authentication) {
        String sellerId = (String) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.getMySales(sellerId));
    }
}
