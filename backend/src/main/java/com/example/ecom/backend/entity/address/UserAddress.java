package com.example.ecom.backend.entity.address;

import com.example.ecom.backend.entity.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** Sổ địa chỉ giao hàng của người dùng (nhiều địa chỉ, 1 địa chỉ mặc định). */
@Entity
@Table(name = "user_addresses", indexes = @Index(name = "idx_user_addresses_user_id", columnList = "user_id, id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Tên gợi nhớ, vd. "Nhà", "Công ty". */
    @Column(length = 50)
    private String label;

    @Column(name = "receiver_name", nullable = false, length = 100)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 20)
    private String receiverPhone;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    /** Tọa độ chọn trên bản đồ / GPS, không bắt buộc. */
    private Double latitude;

    private Double longitude;

    @Builder.Default
    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
