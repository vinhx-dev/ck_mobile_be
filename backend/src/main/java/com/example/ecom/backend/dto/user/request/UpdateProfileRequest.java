package com.example.ecom.backend.dto.user.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Gửi trường nào sửa trường đó; phone/address gửi chuỗi rỗng -> xóa. */
public record UpdateProfileRequest(
        @Size(min = 1, max = 100, message = "Họ tên từ 1 đến 100 ký tự")
        String fullName,

        @Pattern(regexp = "^$|^0\\d{9}$", message = "Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 0")
        String phone,

        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String address
) {
}
