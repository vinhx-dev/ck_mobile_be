package com.example.ecom.backend.dto.chat;

public record ConversationResponse(
        Long customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        ChatMessageResponse lastMessage,
        long unread
) {
}
