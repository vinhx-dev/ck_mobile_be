package com.example.ecom.backend.dto.user.request;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Dùng để thêm hoặc cập nhật mảng routine cho AI của người dùng hiện tại. */
public record UpdateRoutineRequest(
        @NotNull(message = "Routine không được để trống")
        List<Object> routine
) {
}
