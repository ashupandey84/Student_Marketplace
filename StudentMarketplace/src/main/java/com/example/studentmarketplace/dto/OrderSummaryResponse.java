package com.example.studentmarketplace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderSummaryResponse {
    private String id;
    private String productId;
    private String productName;
    private String productImageUrl;
    private String buyerId;
    private String buyerName;
    private String sellerId;
    private String sellerName;
    private double amount;
    private String currency;
    private String paymentStatus;
    private String orderStatus;
    private LocalDateTime createdAt;
    private String razorpayOrderId;
    private String razorpayPaymentId;
}
