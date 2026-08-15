package com.example.studentmarketplace.service;

import com.example.studentmarketplace.domain.Product;
import com.example.studentmarketplace.exception.ForbiddenOperationException;
import com.example.studentmarketplace.repository.OrderRepository;
import com.example.studentmarketplace.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPaymentOrder_shouldRejectSelfPurchase() {
        Product product = Product.builder()
                .id("prod-1")
                .sellerId("user-1")
                .title("Laptop")
                .price(2500)
                .status("available")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        org.mockito.Mockito.when(productRepository.findById("prod-1")).thenReturn(java.util.Optional.of(product));

        assertThrows(ForbiddenOperationException.class,
                () -> paymentService.createPaymentOrder("prod-1", "user-1"));
    }

    @Test
    void createPaymentOrder_shouldRejectSoldProduct() {
        Product product = Product.builder()
                .id("prod-2")
                .sellerId("seller-2")
                .title("Phone")
                .price(1500)
                .status("sold")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        org.mockito.Mockito.when(productRepository.findById("prod-2")).thenReturn(java.util.Optional.of(product));

        assertThrows(IllegalArgumentException.class,
                () -> paymentService.createPaymentOrder("prod-2", "buyer-2"));
    }
}
