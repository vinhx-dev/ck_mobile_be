package com.example.ecom.backend.dto.common;

/**
 * Format response chung cho mọi API: { "success": bool, "message": string, "data": any }
 * (giữ nguyên contract cũ mà app Android ecom_app đang dùng).
 */
public record ApiResponse<T>(boolean success, String message, T data) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "OK", data);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null);
    }
}
