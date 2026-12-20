package com.example.ecom.backend.config;

import com.example.ecom.backend.entity.user.Role;
import com.example.ecom.backend.service.chat.ChatHub;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/** WebSocket chat: /api/ws/chat?token=<access token>. Token sai/hết hạn -> từ chối bắt tay. */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatHub chatHub;
    private final JwtDecoder jwtDecoder;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatHub, "/ws/chat").addInterceptors(new HandshakeInterceptor() {
            @Override
            public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                           WebSocketHandler handler, Map<String, Object> attributes) {
                if (!(request instanceof ServletServerHttpRequest servlet)) return false;
                String token = servlet.getServletRequest().getParameter("token");
                if (token == null || token.isBlank()) return false;
                try {
                    Jwt jwt = jwtDecoder.decode(token);
                    attributes.put(ChatHub.ATTR_USER_ID, Long.valueOf(jwt.getSubject()));
                    attributes.put(ChatHub.ATTR_ADMIN, Role.ROLE_ADMIN.name().equals(jwt.getClaimAsString("role")));
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }

            @Override
            public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                       WebSocketHandler handler, Exception exception) {
            }
        }).setAllowedOriginPatterns("*");
    }
}
