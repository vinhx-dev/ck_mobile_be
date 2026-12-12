package com.example.ecom.backend.dto.category.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Khi sửa: image không gửi -> giữ nguyên, gửi chuỗi rỗng -> xóa ảnh. */
public record CategoryRequest(
        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự")
        String name,

        String image
) {
}
