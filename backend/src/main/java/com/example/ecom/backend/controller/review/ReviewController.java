package com.example.ecom.backend.controller.review;

import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.dto.review.ProductReviewsResponse;
import com.example.ecom.backend.dto.review.ReviewRequest;
import com.example.ecom.backend.dto.review.ReviewResponse;
import com.example.ecom.backend.security.CurrentUser;
import com.example.ecom.backend.service.review.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/orders/{orderId:\\d{1,18}}/review")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long orderId,
                                                            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cảm ơn bạn đã đánh giá", reviewService.create(CurrentUser.id(jwt), orderId, request)));
    }

    @GetMapping("/orders/{orderId:\\d{1,18}}/review")
    public ResponseEntity<ApiResponse<ReviewResponse>> ofOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.ofOrder(CurrentUser.id(jwt), orderId)));
    }

    @GetMapping("/reviews/mine")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> mine(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.mine(CurrentUser.id(jwt))));
    }

    @GetMapping("/reviews/product/{productId:\\d{1,18}}")
    public ResponseEntity<ApiResponse<ProductReviewsResponse>> ofProduct(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.ofProduct(CurrentUser.id(jwt), productId)));
    }

    @PostMapping("/reviews/{id:\\d{1,18}}/like")
    public ResponseEntity<ApiResponse<ReviewResponse>> like(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.toggleLike(CurrentUser.id(jwt), id)));
    }
}
