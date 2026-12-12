package com.example.ecom.backend.controller.cart;

import com.example.ecom.backend.dto.cart.request.AddCartItemRequest;
import com.example.ecom.backend.dto.cart.request.UpdateCartItemRequest;
import com.example.ecom.backend.dto.cart.response.CartResponse;
import com.example.ecom.backend.service.cart.CartService;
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
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> get(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(cartService.getCart(CurrentUser.id(jwt))));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> add(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody AddCartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Đã thêm vào giỏ hàng", cartService.addItem(CurrentUser.id(jwt), request)));
    }

    @PostMapping("/items/{id:\\d{1,18}}/update")
    public ResponseEntity<ApiResponse<CartResponse>> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                          @Valid @RequestBody UpdateCartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật giỏ hàng thành công",
                cartService.updateItem(CurrentUser.id(jwt), id, request)));
    }

    @PostMapping("/items/{id:\\d{1,18}}/delete")
    public ResponseEntity<ApiResponse<CartResponse>> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa khỏi giỏ hàng", cartService.removeItem(CurrentUser.id(jwt), id)));
    }

    @PostMapping("/clear")
    public ResponseEntity<ApiResponse<Void>> clear(@AuthenticationPrincipal Jwt jwt) {
        cartService.clear(CurrentUser.id(jwt));
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa toàn bộ giỏ hàng", null));
    }
}
