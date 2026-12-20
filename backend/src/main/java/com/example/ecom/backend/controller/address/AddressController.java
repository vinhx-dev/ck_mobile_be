package com.example.ecom.backend.controller.address;

import com.example.ecom.backend.dto.address.request.AddressRequest;
import com.example.ecom.backend.dto.address.response.AddressResponse;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.security.CurrentUser;
import com.example.ecom.backend.service.address.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Sổ địa chỉ giao hàng của người dùng đang đăng nhập. */
@RestController
@RequestMapping("/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressResponse>>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(addressService.list(CurrentUser.id(jwt))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponse>> create(@AuthenticationPrincipal Jwt jwt,
                                                             @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đã thêm địa chỉ", addressService.create(CurrentUser.id(jwt), request)));
    }

    @PostMapping("/{id:\\d{1,18}}/update")
    public ResponseEntity<ApiResponse<AddressResponse>> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                             @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật địa chỉ", addressService.update(CurrentUser.id(jwt), id, request)));
    }

    @PostMapping("/{id:\\d{1,18}}/delete")
    public ResponseEntity<ApiResponse<Void>> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        addressService.delete(CurrentUser.id(jwt), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa địa chỉ", null));
    }

    @PostMapping("/{id:\\d{1,18}}/default")
    public ResponseEntity<ApiResponse<AddressResponse>> setDefault(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Đã đặt làm mặc định", addressService.setDefault(CurrentUser.id(jwt), id)));
    }
}
