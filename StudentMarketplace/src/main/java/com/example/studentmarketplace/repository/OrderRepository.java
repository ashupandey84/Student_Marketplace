package com.example.studentmarketplace.repository;

import com.example.studentmarketplace.domain.Order;
import com.example.studentmarketplace.domain.PaymentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends MongoRepository<Order, String> {

    List<Order> findByBuyerIdOrderByCreatedAtDesc(String buyerId);

    List<Order> findBySellerIdOrderByCreatedAtDesc(String sellerId);

    Optional<Order> findFirstByProductIdAndBuyerIdOrderByCreatedAtDesc(String productId, String buyerId);

    Optional<Order> findByRazorpayPaymentId(String razorpayPaymentId);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    boolean existsByProductIdAndPaymentStatus(String productId, PaymentStatus paymentStatus);
}
