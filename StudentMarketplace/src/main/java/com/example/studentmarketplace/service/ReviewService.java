package com.example.studentmarketplace.service;

import com.example.studentmarketplace.domain.Review;
import com.example.studentmarketplace.domain.User;
import com.example.studentmarketplace.dto.ReviewRequest;
import com.example.studentmarketplace.dto.ReviewResponse;
import com.example.studentmarketplace.exception.ResourceNotFoundException;
import com.example.studentmarketplace.repository.ReviewRepository;
import com.example.studentmarketplace.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public ReviewService(ReviewRepository reviewRepository, UserRepository userRepository, UserService userService) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    public ReviewResponse addReview(String reviewerId, ReviewRequest request) {
        if (reviewerId.equals(request.getRevieweeId())) {
            throw new IllegalArgumentException("You cannot review yourself");
        }

        User reviewee = userRepository.findById(request.getRevieweeId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found"));

        Review review = Review.builder()
                .reviewerId(reviewerId)
                .revieweeId(request.getRevieweeId())
                .productId(request.getProductId())
                .rating(request.getRating())
                .comment(request.getComment().trim())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Review savedReview = reviewRepository.save(review);
        log.info("New review submitted by user {} for seller {}", reviewerId, request.getRevieweeId());

        // Recalculate seller rating
        List<Review> sellerReviews = reviewRepository.findByRevieweeId(request.getRevieweeId());
        double avgRating = sellerReviews.stream().mapToDouble(Review::getRating).average().orElse(0.0);
        double roundedRating = Math.round(avgRating * 10.0) / 10.0;

        reviewee.setAverageRating(roundedRating);
        reviewee.setTotalReviews(sellerReviews.size());
        userRepository.save(reviewee);

        return convertToResponse(savedReview);
    }

    public List<ReviewResponse> getReviewsForSeller(String sellerId) {
        List<Review> reviews = reviewRepository.findByRevieweeId(sellerId);
        return reviews.stream()
                .map(this::convertToResponse)
                .toList();
    }

    public ReviewResponse convertToResponse(Review review) {
        User reviewer = userService.getUserById(review.getReviewerId());
        return ReviewResponse.builder()
                .id(review.getId())
                .reviewerId(review.getReviewerId())
                .reviewerName(reviewer.getFirstName() + " " + reviewer.getLastName())
                .revieweeId(review.getRevieweeId())
                .productId(review.getProductId())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
