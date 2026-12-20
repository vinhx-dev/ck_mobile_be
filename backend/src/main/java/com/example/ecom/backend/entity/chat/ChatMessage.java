package com.example.ecom.backend.entity.chat;

import com.example.ecom.backend.entity.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** 1 tin nhắn trong cuộc trò chuyện giữa 1 khách hàng và shop (CSKH). */
@Entity
@Table(name = "chat_messages", indexes = @Index(name = "idx_chat_messages_customer", columnList = "customer_id, id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Khách hàng sở hữu cuộc trò chuyện (mỗi khách 1 cuộc). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    /** true = shop gửi, false = khách gửi. */
    @Column(name = "from_admin", nullable = false)
    private boolean fromAdmin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChatMessageType type;

    /** Nội dung chữ, hoặc URL ảnh. */
    @Column(columnDefinition = "TEXT")
    private String content;

    /** Id sản phẩm / đơn hàng với tin dạng thẻ. */
    @Column(name = "ref_id")
    private Long refId;

    /** Thời điểm bên kia đã xem. */
    @Column(name = "read_at")
    private LocalDateTime readAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
