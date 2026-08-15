package com.example.studentmarketplace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentOrderResponse {
    private String productId;
    private String orderId;
    private String razorpayOrderId;
    private int amount;
    private String currency;
    private String keyId;
    private String message;
}
