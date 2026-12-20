package com.example.ecom.backend.service.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kết nối WebSocket /api/ws/chat?token=...: chỉ dùng để ĐẨY sự kiện xuống app
 * (tin mới, đã xem). Gửi tin đi qua REST để có kiểm tra quyền + lưu DB như mọi API khác.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatHub extends TextWebSocketHandler {

    public static final String ATTR_USER_ID = "chatUserId";
    public static final String ATTR_ADMIN = "chatAdmin";

    private final ObjectMapper objectMapper;
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final Map<Long, Set<String>> byUser = new ConcurrentHashMap<>();
    private final Set<String> admins = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 5000, 512 * 1024);
        sessions.put(session.getId(), safe);
        Long userId = (Long) session.getAttributes().get(ATTR_USER_ID);
        byUser.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session.getId());
        if (Boolean.TRUE.equals(session.getAttributes().get(ATTR_ADMIN))) admins.add(session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // App gửi "ping" để giữ kết nối; không xử lý gì khác.
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        admins.remove(session.getId());
        Long userId = (Long) session.getAttributes().get(ATTR_USER_ID);
        Set<String> ids = byUser.get(userId);
        if (ids != null) {
            ids.remove(session.getId());
            if (ids.isEmpty()) byUser.remove(userId);
        }
    }

    /** Gửi cho khách hàng của cuộc trò chuyện và mọi admin đang online. */
    public void publish(Long customerId, String event, Object data) {
        String json;
        try {
            json = objectMapper.writeValueAsString(Map.of("event", event, "data", data));
        } catch (Exception e) {
            log.warn("Không tạo được sự kiện chat", e);
            return;
        }
        TextMessage msg = new TextMessage(json);
        Set<String> targets = ConcurrentHashMap.newKeySet();
        targets.addAll(admins);
        targets.addAll(byUser.getOrDefault(customerId, Set.of()));
        for (String id : targets) {
            WebSocketSession s = sessions.get(id);
            if (s == null || !s.isOpen()) continue;
            try {
                s.sendMessage(msg);
            } catch (Exception e) {
                log.debug("Gửi WebSocket thất bại: {}", e.getMessage());
            }
        }
    }
}
