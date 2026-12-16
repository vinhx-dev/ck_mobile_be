package com.example.ecom.backend.controller.order;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.order.request.CheckoutCartRequest;
import com.example.ecom.backend.dto.order.request.CreateOrderRequest;
import com.example.ecom.backend.dto.order.response.OrderResponse;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.service.order.OrderService;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** Mua ngay 1 sản phẩm; giá do backend tính. */
    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> create(@AuthenticationPrincipal Jwt jwt,
                                                           @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đặt hàng thành công", orderService.create(CurrentUser.id(jwt), request)));
    }

    /** Đặt hàng từ giỏ (toàn bộ hoặc các dòng được chọn). */
    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> checkout(@AuthenticationPrincipal Jwt jwt,
                                                                   @RequestBody(required = false) CheckoutCartRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đặt hàng thành công", orderService.checkoutCart(CurrentUser.id(jwt), request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> myOrders(@AuthenticationPrincipal Jwt jwt,
                                                                           @RequestParam(required = false) OrderStatus status,
                                                                           PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrders(CurrentUser.id(jwt), status, pageParams)));
    }

    @GetMapping("/{id:\\d{1,18}}")
    public ResponseEntity<ApiResponse<OrderResponse>> myOrder(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrder(CurrentUser.id(jwt), id)));
    }

    @PostMapping("/{id:\\d{1,18}}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Hủy đơn hàng thành công", orderService.cancel(CurrentUser.id(jwt), id)));
    }

    /** Người dùng xác nhận đã nhận hàng khi đơn đang giao. */
    @PostMapping("/{id:\\d{1,18}}/received")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmReceived(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Xác nhận đã nhận hàng thành công",
                orderService.confirmReceived(CurrentUser.id(jwt), id)));
    }
}
