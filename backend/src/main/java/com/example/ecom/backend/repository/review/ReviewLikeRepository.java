package com.example.ecom.backend.repository.review;

import com.example.ecom.backend.entity.review.ReviewLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewLikeRepository extends JpaRepository<ReviewLike, Long> {
    Optional<ReviewLike> findByReviewIdAndUserId(Long reviewId, Long userId);

    @Query("select l.reviewId from ReviewLike l where l.userId = :userId and l.reviewId in :ids")
    List<Long> likedAmong(@Param("userId") Long userId, @Param("ids") Collection<Long> ids);
}
