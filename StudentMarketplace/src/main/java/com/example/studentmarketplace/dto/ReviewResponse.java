package com.example.studentmarketplace.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewResponse {
    private String id;
    private String reviewerId;
    private String reviewerName;
    private String revieweeId;
    private String productId;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;
}
