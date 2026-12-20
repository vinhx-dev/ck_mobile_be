package com.example.ecom.backend.entity.order;

import com.example.ecom.backend.entity.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Đơn hàng (bảng trạng thái đơn hàng).
 * Lưu snapshot tên/ảnh/giá tại thời điểm mua; productId không có FK để admin vẫn xóa được sản phẩm.
 */
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_user_id", columnList = "user_id, id"),
        @Index(name = "idx_orders_checkout_code", columnList = "checkout_code")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "product_image", columnDefinition = "TEXT")
    private String productImage;

    @Column(length = 50)
    private String size;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "total_price", nullable = false, precision = 17, scale = 2)
    private BigDecimal totalPrice;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    // ----- Thông tin giao hàng: lưu lại tại thời điểm đặt, không phụ thuộc hồ sơ người dùng -----
    @Column(name = "receiver_name", length = 100)
    private String receiverName;

    @Column(name = "receiver_phone", length = 20)
    private String receiverPhone;

    @Column(name = "shipping_address", columnDefinition = "TEXT")
    private String shippingAddress;

    @Column(name = "shipping_latitude")
    private Double shippingLatitude;

    @Column(name = "shipping_longitude")
    private Double shippingLongitude;

    @Column(columnDefinition = "TEXT")
    private String note;

    // ----- Thanh toán -----
    /** Các đơn tạo trong cùng 1 lần đặt hàng dùng chung mã này (cũng là vnp_TxnRef khi trả qua VNPAY). */
    @Column(name = "checkout_code", length = 40)
    private String checkoutCode;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    /** Mã giao dịch phía VNPAY (vnp_TransactionNo). */
    @Column(name = "payment_transaction_no", length = 50)
    private String paymentTransactionNo;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    /** Thời điểm giao thành công, dùng cho thống kê doanh thu theo ngày. */
    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
