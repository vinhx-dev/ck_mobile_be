package com.example.ecom.backend.service.product;

import com.example.ecom.backend.entity.product.Product;
import com.example.ecom.backend.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.List;

/** Kiểm tra size người dùng chọn có thuộc danh sách size của sản phẩm. */
public final class ProductSizes {

    private ProductSizes() {
    }

    /** Trả về size đã chuẩn hóa (null nếu sản phẩm không có size). */
    public static String resolve(Product product, String requested) {
        List<String> sizes = product.getSize();
        String size = requested == null || requested.isBlank() ? null : requested.trim();
        if (sizes == null || sizes.isEmpty()) {
            return null;
        }
        if (size == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vui lòng chọn size: " + String.join(", ", sizes));
        }
        return sizes.stream().filter(s -> s.equalsIgnoreCase(size)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "Size không hợp lệ, chỉ có: " + String.join(", ", sizes)));
    }
}
