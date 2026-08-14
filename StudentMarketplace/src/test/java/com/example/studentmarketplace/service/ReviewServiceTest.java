package com.example.studentmarketplace.service;

import com.example.studentmarketplace.domain.Review;
import com.example.studentmarketplace.domain.User;
import com.example.studentmarketplace.dto.ReviewRequest;
import com.example.studentmarketplace.dto.ReviewResponse;
import com.example.studentmarketplace.repository.ReviewRepository;
import com.example.studentmarketplace.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private ReviewService reviewService;

    private User seller;
    private User reviewer;

    @BeforeEach
    void setUp() {
        seller = User.builder()
                .id("seller123")
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@college.edu")
                .averageRating(0.0)
                .totalReviews(0)
                .build();

        reviewer = User.builder()
                .id("buyer456")
                .firstName("John")
                .lastName("Smith")
                .email("john@college.edu")
                .build();
    }

    @Test
    void addReview_Success() {
        ReviewRequest request = ReviewRequest.builder()
                .revieweeId("seller123")
                .rating(5)
                .comment("Great seller!")
                .build();

        Review savedReview = Review.builder()
                .id("rev1")
                .reviewerId("buyer456")
                .revieweeId("seller123")
                .rating(5)
                .comment("Great seller!")
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findById("seller123")).thenReturn(Optional.of(seller));
        when(reviewRepository.save(any(Review.class))).thenReturn(savedReview);
        when(reviewRepository.findByRevieweeId("seller123")).thenReturn(List.of(savedReview));
        when(userService.getUserById("buyer456")).thenReturn(reviewer);

        ReviewResponse response = reviewService.addReview("buyer456", request);

        assertNotNull(response);
        assertEquals("Great seller!", response.getComment());
        assertEquals(5, response.getRating());
        assertEquals("John Smith", response.getReviewerName());
        verify(userRepository).save(seller);
        assertEquals(5.0, seller.getAverageRating());
        assertEquals(1, seller.getTotalReviews());
    }

    @Test
    void addReview_SelfReview_ThrowsException() {
        ReviewRequest request = ReviewRequest.builder()
                .revieweeId("seller123")
                .rating(5)
                .comment("Self praise")
                .build();

        assertThrows(IllegalArgumentException.class, () -> reviewService.addReview("seller123", request));
    }
}
