package com.example.ecom.backend.service.order.impl;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.admin.response.AdminOrderResponse;
import com.example.ecom.backend.dto.order.response.OrderResponse;
import com.example.ecom.backend.entity.history.PurchaseHistory;
import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.order.PaymentMethod;
import com.example.ecom.backend.entity.order.PaymentStatus;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.history.PurchaseHistoryRepository;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    /**
     * Luồng trạng thái hợp lệ (admin): admin chỉ duyệt PENDING -> SHIPPING hoặc hủy khi còn PENDING.
     * Khi đang giao, chỉ người dùng được xác nhận đã nhận (DELIVERED) hoặc hủy; admin chỉ xem.
     */
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.SHIPPING, Set.of(),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final PurchaseHistoryRepository purchaseHistoryRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(Long userId, OrderStatus status, PageParams pageParams) {
        if (pageParams.isCursor()) {
            return PageResponse.ofCursor(
                    orderRepository.findMyByCursor(userId, status, pageParams.cursorId(), pageParams.cursorPageable()),
                    pageParams.pageSize(), Order::getId, OrderResponse::fromEntity);
        }
        return PageResponse.ofPage(orderRepository.findMyByOffset(userId, status, pageParams.offsetPageable()),
                OrderResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Long userId, Long orderId) {
        return OrderResponse.fromEntity(findMyOrder(userId, orderId));
    }

    @Override
    @Transactional
    public OrderResponse cancel(Long userId, Long orderId) {
        Order order = findMyOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.SHIPPING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ hủy được đơn đang chờ xác nhận hoặc đang giao");
        }
        doCancel(order);
        return OrderResponse.fromEntity(order);
    }

    @Override
    @Transactional
    public OrderResponse confirmReceived(Long userId, Long orderId) {
        Order order = findMyOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ xác nhận đã nhận được đơn đang giao");
        }
        deliver(order);
        return OrderResponse.fromEntity(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminOrderResponse> getAll(OrderStatus status, Long userId, PageParams pageParams) {
        if (pageParams.isCursor()) {
            return PageResponse.ofCursor(
                    orderRepository.searchForAdminByCursor(status, userId, pageParams.cursorId(), pageParams.cursorPageable()),
                    pageParams.pageSize(), Order::getId, AdminOrderResponse::fromEntity);
        }
        return PageResponse.ofPage(orderRepository.searchForAdminByOffset(status, userId, pageParams.offsetPageable()),
                AdminOrderResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOrderResponse getById(Long orderId) {
        return AdminOrderResponse.fromEntity(findOrder(orderId));
    }

    @Override
    @Transactional
    public AdminOrderResponse updateStatus(Long orderId, OrderStatus status) {
        Order order = findOrder(orderId);
        if (!TRANSITIONS.get(order.getStatus()).contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Không thể chuyển đơn từ " + order.getStatus() + " sang " + status);
        }
        if (status == OrderStatus.SHIPPING && order.getPaymentMethod() == PaymentMethod.VNPAY
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Đơn thanh toán VNPAY chưa được thanh toán, chưa thể giao");
        }
        switch (status) {
            case CANCELLED -> doCancel(order);
            case DELIVERED -> deliver(order);
            default -> order.setStatus(status);
        }
        return AdminOrderResponse.fromEntity(order);
    }

    /** Hủy đơn: kho chưa bị trừ (chỉ trừ khi đã giao) nên không cần hoàn lại. */
    private void doCancel(Order order) {
        order.setStatus(OrderStatus.CANCELLED);
    }

    /** Đã giao: trừ tồn kho, tăng lượt mua, đánh dấu đã thanh toán và ghi lịch sử mua hàng. */
    private void deliver(Order order) {
        productRepository.findByIdForUpdate(order.getProductId()).ifPresent(p -> {
            if (p.getQuantity() < order.getQuantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Không đủ hàng để giao: \"" + p.getName() + "\" chỉ còn " + p.getQuantity() + " trong kho");
            }
            p.setQuantity(p.getQuantity() - order.getQuantity());
            p.setSoldCount(p.getSoldCount() + order.getQuantity());
        });
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(java.time.LocalDateTime.now());
        // Đã giao thành công = đã thanh toán (COD thu tiền khi giao)
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
            if (order.getPaidAt() == null) order.setPaidAt(java.time.LocalDateTime.now());
        }
        purchaseHistoryRepository.save(PurchaseHistory.builder()
                .user(order.getUser())
                .orderId(order.getId())
                .productId(order.getProductId())
                .productName(order.getProductName())
                .productImage(order.getProductImage())
                .size(order.getSize())
                .unitPrice(order.getUnitPrice())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .build());
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findWithUserById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
    }

    private Order findMyOrder(Long userId, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
    }
}
