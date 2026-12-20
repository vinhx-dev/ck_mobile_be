package com.example.ecom.backend.service.chat;

import com.example.ecom.backend.dto.chat.ChatMessageResponse;
import com.example.ecom.backend.dto.chat.ConversationResponse;
import com.example.ecom.backend.dto.chat.SendMessageRequest;
import com.example.ecom.backend.entity.chat.ChatMessage;
import com.example.ecom.backend.entity.chat.ChatMessageType;
import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.product.Product;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.chat.ChatMessageRepository;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.storage.ImageStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int PAGE_SIZE = 30;

    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ImageStorageService imageStorageService;
    private final ChatHub hub;

    /** Tin nhắn cũ dần (mới nhất trước); beforeId để tải thêm. */
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> messages(Long customerId, Long beforeId) {
        return messageRepository.findPage(customerId, beforeId, PageRequest.of(0, PAGE_SIZE))
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ChatMessageResponse send(Long customerId, boolean fromAdmin, SendMessageRequest request) {
        User customer = customer(customerId);
        String content = request.content() == null ? null : request.content().trim();
        Long refId = null;
        switch (request.type()) {
            case TEXT -> {
                if (content == null || content.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Nội dung không được để trống");
            }
            case PRODUCT -> {
                if (request.refId() == null || !productRepository.existsById(request.refId()))
                    throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
                refId = request.refId();
            }
            case ORDER -> {
                Order order = request.refId() == null ? null : orderRepository.findById(request.refId()).orElse(null);
                if (order == null || !order.getUser().getId().equals(customerId))
                    throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
                refId = order.getId();
            }
            case IMAGE -> throw new ApiException(HttpStatus.BAD_REQUEST, "Gửi ảnh qua /images");
        }
        return save(customer, fromAdmin, request.type(), content, refId);
    }

    @Transactional
    public ChatMessageResponse sendImage(Long customerId, boolean fromAdmin, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Chưa chọn ảnh");
        User customer = customer(customerId);
        String url = imageStorageService.upload(file, "chat");
        return save(customer, fromAdmin, ChatMessageType.IMAGE, url, null);
    }

    /** Đánh dấu đã xem các tin của BÊN KIA. */
    @Transactional
    public void markRead(Long customerId, boolean byAdmin) {
        int changed = messageRepository.markRead(customerId, !byAdmin, LocalDateTime.now());
        if (changed > 0) afterCommit(() -> hub.publish(customerId, "read", Map.of("customerId", customerId, "byAdmin", byAdmin)));
    }

    @Transactional(readOnly = true)
    public long unreadForCustomer(Long customerId) {
        return messageRepository.countByCustomerIdAndFromAdminAndReadAtIsNull(customerId, true);
    }

    @Transactional(readOnly = true)
    public long unreadForAdmin() {
        return messageRepository.countByFromAdminFalseAndReadAtIsNull();
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> conversations() {
        List<ConversationResponse> list = new ArrayList<>();
        for (ChatMessage last : messageRepository.findLatestPerCustomer()) {
            User c = last.getCustomer();
            list.add(new ConversationResponse(c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), toResponse(last),
                    messageRepository.countByCustomerIdAndFromAdminAndReadAtIsNull(c.getId(), false)));
        }
        return list;
    }

    private User customer(Long customerId) {
        return userRepository.findById(customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));
    }

    private ChatMessageResponse save(User customer, boolean fromAdmin, ChatMessageType type, String content, Long refId) {
        ChatMessage m = messageRepository.save(ChatMessage.builder()
                .customer(customer).fromAdmin(fromAdmin).type(type).content(content).refId(refId).build());
        ChatMessageResponse response = toResponse(m);
        afterCommit(() -> hub.publish(customer.getId(), "message", response));
        return response;
    }

    private static void afterCommit(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { r.run(); }
            });
        } else r.run();
    }

    private ChatMessageResponse toResponse(ChatMessage m) {
        String title = null, image = null, status = null;
        java.math.BigDecimal price = null;
        if (m.getType() == ChatMessageType.PRODUCT && m.getRefId() != null) {
            Product p = productRepository.findById(m.getRefId()).orElse(null);
            if (p != null) { title = p.getName(); image = p.getMainImage(); price = p.getPrice(); }
        } else if (m.getType() == ChatMessageType.ORDER && m.getRefId() != null) {
            Order o = orderRepository.findById(m.getRefId()).orElse(null);
            if (o != null) { title = o.getProductName(); image = o.getProductImage(); price = o.getTotalPrice(); status = o.getStatus().name(); }
        }
        return new ChatMessageResponse(m.getId(), m.getCustomer().getId(), m.isFromAdmin(), m.getType().name(),
                m.getContent(), m.getRefId(), title, image, price, status, m.getCreatedAt(), m.getReadAt());
    }
}
