package com.example.ecom.backend.dto.product.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dùng chung cho thêm và sửa sản phẩm.
 * Khi sửa, các trường tùy chọn (image, size, description, soldCount, forAI) nếu không gửi thì giữ nguyên.
 * size là mảng; gửi mảng rỗng [] sẽ xóa hết size.
 * Riêng forAI gửi null tường minh sẽ xóa giá trị hiện có.
 */
public record ProductRequest(
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
        String name,

        @NotNull(message = "Giá không được để trống")
        @DecimalMin(value = "0", message = "Giá không được âm")
        @Digits(integer = 13, fraction = 2, message = "Giá tối đa 13 chữ số phần nguyên và 2 chữ số thập phân")
        BigDecimal price,

        String description,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 0, message = "Số lượng không được âm")
        Integer quantity,

        @Min(value = 0, message = "Số lượt mua không được âm")
        Integer soldCount,

        /** Danh sách URL ảnh. Không gửi -> giữ nguyên; gửi [] -> xóa hết. */
        List<@NotBlank(message = "URL ảnh không được để trống") String> image,

        List<@NotBlank(message = "Size không được để trống") @Size(max = 50, message = "Size tối đa 50 ký tự") String> size,

        /** Id danh mục. Không gửi -> giữ nguyên; gửi 0 -> bỏ danh mục. */
        @Min(value = 0, message = "Id danh mục không hợp lệ")
        Long categoryId,

        JsonNode forAI,

        /**
         * Vị trí (từ 0) của ảnh dùng cho AI (tìm kiếm bằng ảnh + thử đồ) trong danh sách ảnh SAU khi lưu
         * (các link trong image, rồi tới file mới upload). Không gửi -> giữ nguyên; gửi -1 -> bỏ chọn (dùng ảnh đại diện).
         */
        @Min(value = -1, message = "Vị trí ảnh AI không hợp lệ")
        Integer aiImageIndex
) {
}
