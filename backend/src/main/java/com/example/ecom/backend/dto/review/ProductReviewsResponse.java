package com.example.ecom.backend.dto.review;

import java.util.List;

/** average: điểm trung bình (0 khi chưa có); stars[i] = số đánh giá (i+1) sao. */
public record ProductReviewsResponse(double average, long count, long[] stars, List<ReviewResponse> items) {
}
