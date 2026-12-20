package com.example.ecom.backend.dto.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Tin nhắn; với thẻ sản phẩm/đơn hàng kèm sẵn thông tin để hiển thị. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatMessageResponse(
        Long id,
        Long customerId,
        boolean fromAdmin,
        String type,
        String content,
        Long refId,
        String refTitle,
        String refImage,
        BigDecimal refPrice,
        String refStatus,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {
}
