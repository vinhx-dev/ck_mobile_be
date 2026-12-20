package com.example.ecom.backend.repository.review;

import com.example.ecom.backend.entity.review.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    @Query("select r from Review r join fetch r.user where r.productId = :productId order by r.likeCount desc, r.id desc")
    List<Review> findByProduct(@Param("productId") Long productId);

    List<Review> findByUserIdOrderByIdDesc(Long userId);

    Optional<Review> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);

    /** [số đánh giá, điểm trung bình] */
    @Query("select count(r), coalesce(avg(r.rating), 0) from Review r where r.productId = :productId")
    List<Object[]> summary(@Param("productId") Long productId);
}
