package com.example.studentmarketplace.service;

import com.example.studentmarketplace.domain.Product;
import com.example.studentmarketplace.dto.ProductRequest;
import com.example.studentmarketplace.dto.ProductResponse;
import com.example.studentmarketplace.exception.ForbiddenOperationException;
import com.example.studentmarketplace.exception.ResourceNotFoundException;
import com.example.studentmarketplace.exception.UnauthorizedException;
import com.example.studentmarketplace.repository.ProductRepository;
import com.example.studentmarketplace.repository.ReviewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final UserService userService;

    public ProductService(ProductRepository productRepository, ReviewRepository reviewRepository, UserService userService) {
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.userService = userService;
    }

    public Product createProduct(String sellerId, ProductRequest request) {
        Product product = Product.builder()
                .sellerId(sellerId)
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .price(request.getPrice())
                .category(request.getCategory().trim())
                .imageUrls(sanitizeImageUrls(request.getImageUrls()))
                .condition(request.getCondition().trim())
                .location(request.getLocation().trim())
                .status("available")
                .negotiable(request.isNegotiable())
                .tags(request.getTags() != null ? request.getTags().trim() : null)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .views(0)
                .favorites(0)
                .build();

        return productRepository.save(product);
    }

    public Product getProductById(String id) {
        Product product = findExistingProduct(id);
        // Increment views
        product.setViews(product.getViews() + 1);
        productRepository.save(product);
        return product;
    }

    public Product updateProduct(String productId, String userId, ProductRequest request) {
        Product product = findExistingProduct(productId);
        
        if (!product.getSellerId().equals(userId)) {
            throw new UnauthorizedException("You can only edit your own products");
        }

        product.setTitle(request.getTitle().trim());
        product.setDescription(request.getDescription().trim());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory().trim());
        product.setImageUrls(sanitizeImageUrls(request.getImageUrls()));
        product.setCondition(request.getCondition().trim());
        product.setLocation(request.getLocation().trim());
        product.setNegotiable(request.isNegotiable());
        product.setTags(request.getTags() != null ? request.getTags().trim() : null);
        product.setUpdatedAt(LocalDateTime.now());

        return productRepository.save(product);
    }

    public void deleteProduct(String productId, String userId) {
        Product product = findExistingProduct(productId);
        
        if (!product.getSellerId().equals(userId)) {
            throw new UnauthorizedException("You can only delete your own products");
        }

        productRepository.delete(product);
    }

    public List<Product> getProductsBySeller(String sellerId) {
        return productRepository.findBySellerId(sellerId);
    }

    public Page<Product> getAllAvailableProducts(Pageable pageable) {
        return productRepository.findAllAvailable(pageable);
    }

    public Page<Product> searchByKeyword(String keyword, Pageable pageable) {
        return productRepository.searchByKeyword(keyword, pageable);
    }

    public Page<Product> filterByCategory(String category, Pageable pageable) {
        return productRepository.findByCategory(category, pageable);
    }

    public Page<Product> filterByPriceRange(double minPrice, double maxPrice, Pageable pageable) {
        return productRepository.findByPriceRange(minPrice, maxPrice, pageable);
    }

    public void markAsSold(String productId, String userId) {
        Product product = findExistingProduct(productId);
        
        if (!product.getSellerId().equals(userId)) {
            throw new UnauthorizedException("You can only mark your own products as sold");
        }

        markProductSold(product);
    }

    public Product purchaseProduct(String productId, String buyerId) {
        Product product = findExistingProduct(productId);

        if (product.getSellerId().equals(buyerId)) {
            throw new ForbiddenOperationException("You cannot purchase your own product.");
        }

        if (!"available".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException("This product is no longer available for purchase.");
        }

        markProductSold(product);
        return product;
    }

    public ProductResponse convertToResponse(Product product) {
        var seller = userService.getUserById(product.getSellerId());
        List<String> imageUrls = sanitizeImageUrls(product.getImageUrls());

        return ProductResponse.builder()
                .id(product.getId())
                .title(product.getTitle())
                .description(product.getDescription())
                .price(product.getPrice())
                .category(product.getCategory())
                .imageUrls(imageUrls)
                .condition(product.getCondition())
                .location(product.getLocation())
                .status(product.getStatus())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .views(product.getViews())
                .favorites(product.getFavorites())
                .negotiable(product.isNegotiable())
                .tags(product.getTags())
                .sellerName(seller.getFirstName() + " " + seller.getLastName())
                .sellerId(product.getSellerId())
                .sellerRating(seller.getAverageRating())
                .build();
    }

    private Product findExistingProduct(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void markProductSold(Product product) {
        product.setStatus("sold");
        product.setSoldAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);
    }

    private List<String> sanitizeImageUrls(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return List.of();
        }

        Set<String> uniqueUrls = new LinkedHashSet<>();
        for (String imageUrl : imageUrls) {
            if (imageUrl == null) {
                continue;
            }

            String normalized = imageUrl.trim();
            if (normalized.isEmpty()) {
                continue;
            }

            uniqueUrls.add(normalized);
        }

        return new ArrayList<>(uniqueUrls);
    }
}
