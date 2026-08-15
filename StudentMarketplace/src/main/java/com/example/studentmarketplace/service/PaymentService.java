package com.example.studentmarketplace.service;

import com.example.studentmarketplace.domain.Order;
import com.example.studentmarketplace.domain.OrderStatus;
import com.example.studentmarketplace.domain.PaymentStatus;
import com.example.studentmarketplace.domain.Product;
import com.example.studentmarketplace.domain.User;
import com.example.studentmarketplace.dto.OrderSummaryResponse;
import com.example.studentmarketplace.dto.PaymentOrderRequest;
import com.example.studentmarketplace.dto.PaymentOrderResponse;
import com.example.studentmarketplace.dto.PaymentVerifyRequest;
import com.example.studentmarketplace.exception.ForbiddenOperationException;
import com.example.studentmarketplace.exception.ResourceNotFoundException;
import com.example.studentmarketplace.repository.OrderRepository;
import com.example.studentmarketplace.repository.ProductRepository;
import com.example.studentmarketplace.repository.UserRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PaymentService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Value("${razorpay.key.id:}")
    private String keyId;

    @Value("${razorpay.key.secret:}")
    private String keySecret;

    public PaymentService(ProductRepository productRepository, OrderRepository orderRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public PaymentOrderResponse createPaymentOrder(String productId, String buyerId) {
        Product product = findExistingProduct(productId);

        if (buyerId.equals(product.getSellerId())) {
            throw new ForbiddenOperationException("You cannot purchase your own product.");
        }

        if (!"available".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException("This product is no longer available for purchase.");
        }

        if (orderRepository.existsByProductIdAndPaymentStatus(productId, PaymentStatus.PAID)) {
            throw new IllegalArgumentException("This product has already been sold.");
        }

        long amountInPaise = Math.round(product.getPrice() * 100);
        if (amountInPaise <= 0) {
            throw new IllegalArgumentException("Invalid product amount.");
        }

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountInPaise);
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "receipt_" + productId + "_" + System.currentTimeMillis());

        String rzpOrderId;
        if (isDummyKey()) {
            rzpOrderId = "order_mock_" + System.currentTimeMillis();
        } else {
            try {
                RazorpayClient razorpayClient = createClient();
                com.razorpay.Order razorpayOrder = razorpayClient.orders.create(orderRequest);
                rzpOrderId = razorpayOrder.get("id").toString();
            } catch (RazorpayException e) {
                throw new IllegalStateException("Failed to create Razorpay order: " + e.getMessage(), e);
            }
        }

        Order order = Order.builder()
                .productId(productId)
                .buyerId(buyerId)
                .sellerId(product.getSellerId())
                .amount(product.getPrice())
                .currency("INR")
                .razorpayOrderId(rzpOrderId)
                .paymentStatus(PaymentStatus.CREATED)
                .orderStatus(OrderStatus.PENDING)
                .productName(product.getTitle())
                .productImageUrl(getPrimaryImage(product))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);

        return PaymentOrderResponse.builder()
                .productId(productId)
                .orderId(savedOrder.getId())
                .razorpayOrderId(savedOrder.getRazorpayOrderId())
                .amount((int) amountInPaise)
                .currency("INR")
                .keyId(this.keyId)
                .message("Razorpay order created successfully")
                .build();
    }

    public Map<String, Object> verifyPayment(PaymentVerifyRequest request, String buyerId) {
        if (request == null || !StringUtils.hasText(request.getProductId())) {
            throw new IllegalArgumentException("Product ID is required for payment verification.");
        }

        if (!StringUtils.hasText(request.getRazorpayOrderId())
                || !StringUtils.hasText(request.getRazorpayPaymentId())
                || !StringUtils.hasText(request.getRazorpaySignature())) {
            throw new IllegalArgumentException("Payment verification details are incomplete.");
        }

        Product product = findExistingProduct(request.getProductId());
        if (!"available".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException("This product is no longer available for purchase.");
        }

        Optional<Order> existingOrder = orderRepository.findFirstByProductIdAndBuyerIdOrderByCreatedAtDesc(request.getProductId(), buyerId);
        if (existingOrder.isPresent()) {
            Order order = existingOrder.get();
            if (PaymentStatus.PAID.equals(order.getPaymentStatus()) || order.getRazorpayPaymentId() != null) {
                throw new IllegalArgumentException("Duplicate payment attempt detected.");
            }
        }

        Optional<Order> samePaymentOrder = orderRepository.findByRazorpayPaymentId(request.getRazorpayPaymentId());
        if (samePaymentOrder.isPresent() && PaymentStatus.PAID.equals(samePaymentOrder.get().getPaymentStatus())) {
            throw new IllegalArgumentException("This payment has already been processed.");
        }

        if (!isDummyKey() && !request.getRazorpayOrderId().startsWith("order_mock_")) {
            String data = request.getRazorpayOrderId() + "|" + request.getRazorpayPaymentId();
            try {
                Utils.verifySignature(data, request.getRazorpaySignature(), keySecret);
            } catch (RazorpayException e) {
                throw new IllegalArgumentException("Invalid payment signature.");
            }
        }

        Order order = existingOrder.orElseGet(() -> orderRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found for verification.")));

        if (!request.getRazorpayOrderId().equals(order.getRazorpayOrderId())) {
            throw new IllegalArgumentException("Razorpay order mismatch.");
        }

        if (!buyerId.equals(order.getBuyerId())) {
            throw new ForbiddenOperationException("You are not authorized to verify this payment.");
        }

        if (!product.getSellerId().equals(order.getSellerId())) {
            throw new IllegalArgumentException("Product and order seller mismatch.");
        }

        if (Double.compare(product.getPrice(), order.getAmount()) != 0) {
            throw new IllegalArgumentException("Product amount mismatch during payment verification.");
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setRazorpayPaymentId(request.getRazorpayPaymentId());
        order.setRazorpaySignature(request.getRazorpaySignature());
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        product.setStatus("sold");
        product.setUpdatedAt(LocalDateTime.now());
        product.setSoldAt(LocalDateTime.now());
        productRepository.save(product);

        User seller = userRepository.findById(product.getSellerId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found for completed payment"));

        return Map.of(
                "message", "Payment successful",
                "orderId", order.getId(),
                "paymentId", request.getRazorpayPaymentId(),
                "productId", product.getId(),
                "productName", product.getTitle(),
                "amount", order.getAmount(),
                "currency", order.getCurrency(),
                "sellerName", seller.getFirstName() + " " + seller.getLastName(),
                "status", order.getPaymentStatus().name(),
                "orderStatus", order.getOrderStatus().name()
        );
    }

    public List<OrderSummaryResponse> getMyOrders(String buyerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId).stream()
                .map(this::toOrderSummaryResponse)
                .toList();
    }

    public List<OrderSummaryResponse> getMySales(String sellerId) {
        return orderRepository.findBySellerIdOrderByCreatedAtDesc(sellerId).stream()
                .map(this::toOrderSummaryResponse)
                .toList();
    }

    private Product findExistingProduct(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private boolean isDummyKey() {
        return !StringUtils.hasText(keyId) || !StringUtils.hasText(keySecret)
                || keyId.startsWith("dummy_") || keySecret.startsWith("dummy_");
    }

    private RazorpayClient createClient() throws RazorpayException {
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(keySecret)) {
            throw new IllegalStateException("Razorpay credentials are not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }
        return new RazorpayClient(keyId, keySecret);
    }

    private String getPrimaryImage(Product product) {
        if (product.getImageUrls() == null || product.getImageUrls().isEmpty()) {
            return null;
        }
        return product.getImageUrls().get(0);
    }

    private OrderSummaryResponse toOrderSummaryResponse(Order order) {
        Product product = productRepository.findById(order.getProductId())
                .orElse(null);
        User buyer = userRepository.findById(order.getBuyerId()).orElse(null);
        User seller = userRepository.findById(order.getSellerId()).orElse(null);

        return OrderSummaryResponse.builder()
                .id(order.getId())
                .productId(order.getProductId())
                .productName(product != null ? product.getTitle() : order.getProductName())
                .productImageUrl(product != null ? getPrimaryImage(product) : order.getProductImageUrl())
                .buyerId(order.getBuyerId())
                .buyerName(buyer != null ? buyer.getFirstName() + " " + buyer.getLastName() : "Unknown Buyer")
                .sellerId(order.getSellerId())
                .sellerName(seller != null ? seller.getFirstName() + " " + seller.getLastName() : "Unknown Seller")
                .amount(order.getAmount())
                .currency(order.getCurrency())
                .paymentStatus(order.getPaymentStatus() != null ? order.getPaymentStatus().name() : PaymentStatus.CREATED.name())
                .orderStatus(order.getOrderStatus() != null ? order.getOrderStatus().name() : OrderStatus.PENDING.name())
                .createdAt(order.getCreatedAt())
                .razorpayOrderId(order.getRazorpayOrderId())
                .razorpayPaymentId(order.getRazorpayPaymentId())
                .build();
    }
}
