package com.example.ecom.backend.service.order;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.order.request.CheckoutCartRequest;
import com.example.ecom.backend.dto.order.request.CreateOrderRequest;
import com.example.ecom.backend.dto.admin.response.AdminOrderResponse;
import com.example.ecom.backend.dto.order.response.OrderResponse;
import com.example.ecom.backend.entity.order.OrderStatus;

import java.util.List;

public interface OrderService {

    // Người dùng
    OrderResponse create(Long userId, CreateOrderRequest request);

    List<OrderResponse> checkoutCart(Long userId, CheckoutCartRequest request);

    PageResponse<OrderResponse> getMyOrders(Long userId, OrderStatus status, PageParams pageParams);

    OrderResponse getMyOrder(Long userId, Long orderId);

    OrderResponse cancel(Long userId, Long orderId);

    /** Người dùng xác nhận đã nhận hàng (SHIPPING -> DELIVERED). */
    OrderResponse confirmReceived(Long userId, Long orderId);

    // Admin
    PageResponse<AdminOrderResponse> getAll(OrderStatus status, Long userId, PageParams pageParams);

    AdminOrderResponse getById(Long orderId);

    AdminOrderResponse updateStatus(Long orderId, OrderStatus status);
}
