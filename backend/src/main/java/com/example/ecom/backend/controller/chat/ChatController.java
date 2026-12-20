package com.example.ecom.backend.controller.chat;

import com.example.ecom.backend.dto.chat.ChatMessageResponse;
import com.example.ecom.backend.dto.chat.ConversationResponse;
import com.example.ecom.backend.dto.chat.SendMessageRequest;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.security.CurrentUser;
import com.example.ecom.backend.service.chat.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Chat CSKH: /chat/** cho khách (cuộc trò chuyện của chính mình), /admin/chats/** cho shop. */
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/chat/messages")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> myMessages(@AuthenticationPrincipal Jwt jwt,
                                                                           @RequestParam(required = false) Long before) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.messages(CurrentUser.id(jwt), before)));
    }

    @PostMapping("/chat/messages")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> send(@AuthenticationPrincipal Jwt jwt,
                                                               @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.send(CurrentUser.id(jwt), false, request)));
    }

    @PostMapping(value = "/chat/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ChatMessageResponse>> sendImage(@AuthenticationPrincipal Jwt jwt,
                                                                    @RequestPart("image") MultipartFile image) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.sendImage(CurrentUser.id(jwt), false, image)));
    }

    @PostMapping("/chat/read")
    public ResponseEntity<ApiResponse<Void>> read(@AuthenticationPrincipal Jwt jwt) {
        chatService.markRead(CurrentUser.id(jwt), false);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/chat/unread")
    public ResponseEntity<ApiResponse<Long>> unread(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.unreadForCustomer(CurrentUser.id(jwt))));
    }

    // ---------- Admin ----------

    @GetMapping("/admin/chats")
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> conversations() {
        return ResponseEntity.ok(ApiResponse.ok(chatService.conversations()));
    }

    @GetMapping("/admin/chats/unread")
    public ResponseEntity<ApiResponse<Long>> adminUnread() {
        return ResponseEntity.ok(ApiResponse.ok(chatService.unreadForAdmin()));
    }

    @GetMapping("/admin/chats/{customerId:\\d{1,18}}/messages")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> messages(@PathVariable Long customerId,
                                                                         @RequestParam(required = false) Long before) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.messages(customerId, before)));
    }

    @PostMapping("/admin/chats/{customerId:\\d{1,18}}/messages")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> reply(@PathVariable Long customerId,
                                                                @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.send(customerId, true, request)));
    }

    @PostMapping(value = "/admin/chats/{customerId:\\d{1,18}}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ChatMessageResponse>> replyImage(@PathVariable Long customerId,
                                                                     @RequestPart("image") MultipartFile image) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.sendImage(customerId, true, image)));
    }

    @PostMapping("/admin/chats/{customerId:\\d{1,18}}/read")
    public ResponseEntity<ApiResponse<Void>> adminRead(@PathVariable Long customerId) {
        chatService.markRead(customerId, true);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
