package com.example.ecom.backend.dto.chat;

import com.example.ecom.backend.entity.chat.ChatMessageType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(@NotNull ChatMessageType type, @Size(max = 2000) String content, Long refId) {
}
