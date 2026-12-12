package com.example.ecom.backend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Ném ra từ Service khi cần trả lỗi nghiệp vụ với HTTP status cụ thể. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
