package com.example.studentmarketplace.controller;

import com.example.studentmarketplace.dto.ReviewRequest;
import com.example.studentmarketplace.dto.ReviewResponse;
import com.example.studentmarketplace.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {
        String reviewerId = (String) authentication.getPrincipal();
        ReviewResponse response = reviewService.addReview(reviewerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<List<ReviewResponse>> getSellerReviews(@PathVariable String sellerId) {
        List<ReviewResponse> reviews = reviewService.getReviewsForSeller(sellerId);
        return ResponseEntity.ok(reviews);
    }
}
