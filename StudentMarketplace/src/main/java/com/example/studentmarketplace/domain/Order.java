package com.example.studentmarketplace.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    private String id;

    @Indexed
    private String productId;

    @Indexed
    private String buyerId;

    @Indexed
    private String sellerId;

    private double amount;
    private String currency;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpaySignature;

    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.CREATED;

    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.PENDING;

    private String productName;
    private String productImageUrl;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
