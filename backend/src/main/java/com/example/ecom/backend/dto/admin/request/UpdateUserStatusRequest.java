package com.example.ecom.backend.dto.admin.request;

import com.example.ecom.backend.entity.user.UserStatus;
import jakarta.validation.constraints.NotNull;

/** Chỉ nhận ACTIVE (mở khóa) hoặc BLOCKED (khóa). */
public record UpdateUserStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        UserStatus status
) {
}
