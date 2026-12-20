package com.example.ecom.backend.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ReviewRequest(@Min(value = 1, message = "Chọn từ 1 đến 5 sao") @Max(value = 5, message = "Chọn từ 1 đến 5 sao") int rating,
                            @Size(max = 1000, message = "Nhận xét tối đa 1000 ký tự") String comment) {
}
