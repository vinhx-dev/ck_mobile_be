package com.example.ecom.backend.entity.product;

import com.example.ecom.backend.entity.category.Category;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_products_category_id", columnList = "category_id, id"),
        @Index(name = "idx_products_quantity", columnList = "quantity, id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Danh mục, không bắt buộc. Xóa danh mục thì sản phẩm về null. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private Integer quantity;

    /** Số lượt mua. */
    @Builder.Default
    @Column(name = "sold_count", nullable = false)
    private Integer soldCount = 0;

    /** Danh sách URL ảnh sản phẩm, ảnh đầu tiên là ảnh đại diện. Lưu dạng mảng JSON (jsonb). */
    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "image", columnDefinition = "jsonb")
    private List<String> image = new ArrayList<>();

    /** Ảnh đại diện (ảnh đầu tiên), null nếu chưa có ảnh. */
    public String getMainImage() {
        return image == null || image.isEmpty() ? null : image.get(0);
    }

    /**
     * Ảnh admin gắn cờ "dùng cho AI": embedding-worker phân tích/tìm kiếm bằng ảnh này và app dùng nó để ghép thử đồ.
     * null = chưa chọn -> dùng ảnh đại diện. Luôn là một link trong {@link #image}.
     */
    @Column(name = "ai_image", columnDefinition = "TEXT")
    private String aiImage;

    /** Ảnh thật sự dùng cho AI: ảnh được gắn cờ nếu còn trong danh sách, không thì ảnh đại diện. */
    public String getEffectiveAiImage() {
        return aiImage != null && image != null && image.contains(aiImage) ? aiImage : getMainImage();
    }

    /** Danh sách kích cỡ, không bắt buộc. Lưu dạng mảng JSON (jsonb). */
    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sizes", columnDefinition = "jsonb")
    private List<String> size = new ArrayList<>();

    /** Chuỗi JSON tùy ý, lưu bằng kiểu jsonb của PostgreSQL. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "for_ai", columnDefinition = "jsonb")
    private String forAI;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
