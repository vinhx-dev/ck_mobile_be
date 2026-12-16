package com.example.ecom.backend.controller.admin;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.admin.request.UpdateUserStatusRequest;
import com.example.ecom.backend.dto.admin.response.*;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.dto.order.request.UpdateOrderStatusRequest;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.user.UserStatus;
import com.example.ecom.backend.security.CurrentUser;
import com.example.ecom.backend.service.admin.AdminStatsService;
import com.example.ecom.backend.service.admin.AdminUserService;
import com.example.ecom.backend.service.order.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Mọi API /admin/** cần ROLE_ADMIN. */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;
    private final AdminStatsService statsService;
    private final AdminUserService adminUserService;

    // ---------- Thống kê ----------

    @GetMapping("/stats/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(statsService.dashboard()));
    }

    @GetMapping("/stats/top-products")
    public ResponseEntity<ApiResponse<List<TopProductResponse>>> topProducts(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.ok(statsService.topProducts(limit)));
    }

    @GetMapping("/stats/categories")
    public ResponseEntity<ApiResponse<List<CategoryStatResponse>>> categoryStats() {
        return ResponseEntity.ok(ApiResponse.ok(statsService.categories()));
    }

    // ---------- Thống kê sản phẩm ----------

    /** Sản phẩm sắp hết hàng (số lượng <= threshold). */
    @GetMapping("/products/low-stock")
    public ResponseEntity<ApiResponse<PageResponse<TopProductResponse>>> lowStock(
            @RequestParam(defaultValue = "5") int threshold,
            PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(statsService.lowStock(threshold, pageParams)));
    }

    // ---------- Đơn hàng ----------

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<PageResponse<AdminOrderResponse>>> orders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long userId,
            PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getAll(status, userId, pageParams)));
    }

    @GetMapping("/orders/{id:\\d{1,18}}")
    public ResponseEntity<ApiResponse<AdminOrderResponse>> order(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getById(id)));
    }

    /** Admin chỉ chuyển PENDING -> SHIPPING hoặc hủy khi PENDING; đã nhận/hủy khi đang giao do người dùng xác nhận. */
    @PostMapping("/orders/{id:\\d{1,18}}/status")
    public ResponseEntity<ApiResponse<AdminOrderResponse>> updateOrderStatus(@PathVariable Long id,
                                                                           @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật trạng thái đơn hàng thành công",
                orderService.updateStatus(id, request.status())));
    }

    // ---------- Người dùng ----------

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserStatus status,
            PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.search(keyword, status, pageParams)));
    }

    /** Thông tin + thống kê mua sắm của 1 người dùng. */
    @GetMapping("/users/{id:\\d{1,18}}")
    public ResponseEntity<ApiResponse<AdminUserDetailResponse>> user(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.getDetail(id)));
    }

    /** Khóa (BLOCKED) / mở khóa (ACTIVE) tài khoản. */
    @PostMapping("/users/{id:\\d{1,18}}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(@AuthenticationPrincipal Jwt jwt,
                                                                    @PathVariable Long id,
                                                                    @Valid @RequestBody UpdateUserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật trạng thái người dùng thành công",
                adminUserService.updateStatus(CurrentUser.id(jwt), id, request.status())));
    }
}
