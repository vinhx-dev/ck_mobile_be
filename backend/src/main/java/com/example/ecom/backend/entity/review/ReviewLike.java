package com.example.ecom.backend.entity.review;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_likes", uniqueConstraints = @UniqueConstraint(name = "uk_review_likes", columnNames = {"review_id", "user_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewLike {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "review_id", nullable = false)
    private Long reviewId;

    @Column(name = "user_id", nullable = false)
    private Long userId;
}
