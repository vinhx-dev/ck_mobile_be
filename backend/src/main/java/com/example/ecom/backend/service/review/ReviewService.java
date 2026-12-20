package com.example.ecom.backend.service.review;

import com.example.ecom.backend.dto.review.ProductReviewsResponse;
import com.example.ecom.backend.dto.review.ReviewRequest;
import com.example.ecom.backend.dto.review.ReviewResponse;
import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.review.Review;
import com.example.ecom.backend.entity.review.ReviewLike;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.review.ReviewLikeRepository;
import com.example.ecom.backend.repository.review.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Chỉ người đã mua và đã nhận hàng (đơn DELIVERED của chính mình) mới được đánh giá, mỗi đơn 1 lần.
 * Người khác chỉ được thích (like) đánh giá, không thích đánh giá của chính mình.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository likeRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public ReviewResponse create(Long userId, Long orderId, ReviewRequest request) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (order.getStatus() != OrderStatus.DELIVERED)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ đánh giá được sau khi đã nhận hàng");
        if (reviewRepository.existsByOrderId(orderId))
            throw new ApiException(HttpStatus.CONFLICT, "Bạn đã đánh giá đơn hàng này");
        String comment = request.comment() == null ? null : request.comment().trim();
        Review review = Review.builder().user(order.getUser()).productId(order.getProductId()).orderId(orderId)
                .productName(order.getProductName()).productImage(order.getProductImage()).size(order.getSize())
                .rating(request.rating()).comment(comment == null || comment.isEmpty() ? null : comment).build();
        try {
            review = reviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "Bạn đã đánh giá đơn hàng này");
        }
        return toResponse(review, userId, Set.of());
    }

    /** Đánh giá của 1 đơn (null nếu chưa đánh giá). */
    @Transactional(readOnly = true)
    public ReviewResponse ofOrder(Long userId, Long orderId) {
        orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        return reviewRepository.findByOrderId(orderId).map(r -> toResponse(r, userId, Set.of())).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> mine(Long userId) {
        return reviewRepository.findByUserIdOrderByIdDesc(userId).stream().map(r -> toResponse(r, userId, Set.of())).toList();
    }

    @Transactional(readOnly = true)
    public ProductReviewsResponse ofProduct(Long userId, Long productId) {
        List<Review> reviews = reviewRepository.findByProduct(productId);
        long[] stars = new long[5];
        long sum = 0;
        for (Review r : reviews) { stars[r.getRating() - 1]++; sum += r.getRating(); }
        Set<Long> liked = reviews.isEmpty() ? Set.of()
                : new HashSet<>(likeRepository.likedAmong(userId, reviews.stream().map(Review::getId).toList()));
        double avg = reviews.isEmpty() ? 0 : Math.round(sum * 10.0 / reviews.size()) / 10.0;
        return new ProductReviewsResponse(avg, reviews.size(), stars,
                reviews.stream().map(r -> toResponse(r, userId, liked)).toList());
    }

    /** Bấm lần 1 thích, lần 2 bỏ thích. */
    @Transactional
    public ReviewResponse toggleLike(Long userId, Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá"));
        if (review.getUser().getId().equals(userId))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Không thể thích đánh giá của chính mình");
        var existing = likeRepository.findByReviewIdAndUserId(reviewId, userId);
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            review.setLikeCount(Math.max(0, review.getLikeCount() - 1));
            liked = false;
        } else {
            likeRepository.save(ReviewLike.builder().reviewId(reviewId).userId(userId).build());
            review.setLikeCount(review.getLikeCount() + 1);
            liked = true;
        }
        return toResponse(review, userId, liked ? Set.of(reviewId) : Set.of());
    }

    private ReviewResponse toResponse(Review r, Long me, Set<Long> liked) {
        String name = r.getUser().getFullName();
        return new ReviewResponse(r.getId(), r.getProductId(), r.getOrderId(), r.getProductName(), r.getProductImage(),
                r.getSize(), maskName(name), r.getUser().getAvatar(), r.getRating(), r.getComment(), r.getLikeCount(),
                liked.contains(r.getId()), r.getUser().getId().equals(me), r.getCreatedAt());
    }

    /** "Nguyễn Văn An" -> "N***n An": giữ riêng tư cho người mua. */
    private static String maskName(String name) {
        if (name == null || name.isBlank()) return "Người mua";
        String n = name.trim();
        int space = n.lastIndexOf(' ');
        if (space < 0) return n.length() <= 2 ? n.charAt(0) + "*" : n.charAt(0) + "***" + n.charAt(n.length() - 1);
        String head = n.substring(0, space);
        return head.charAt(0) + "***" + head.charAt(head.length() - 1) + n.substring(space);
    }
}
