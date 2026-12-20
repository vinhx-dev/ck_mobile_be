package com.example.ecom.backend.dto.review;

import java.time.LocalDateTime;

public record ReviewResponse(Long id, Long productId, Long orderId, String productName, String productImage, String size,
                             String userName, String userAvatar, int rating, String comment, int likeCount,
                             boolean likedByMe, boolean mine, LocalDateTime createdAt) {
}
