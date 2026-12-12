package com.example.ecom.backend.controller.history;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.history.response.PurchaseHistoryResponse;
import com.example.ecom.backend.service.history.PurchaseHistoryService;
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
@RequestMapping("/purchase-history")
@RequiredArgsConstructor
public class PurchaseHistoryController {

    private final PurchaseHistoryService service;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<PurchaseHistoryResponse>>> get(@AuthenticationPrincipal Jwt jwt,
                                                                                 PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(service.getMyHistory(CurrentUser.id(jwt), pageParams)));
    }

    @PostMapping("/{id:\\d{1,18}}/delete")
    public ResponseEntity<ApiResponse<Void>> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(CurrentUser.id(jwt), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa lịch sử mua hàng", null));
    }

    @PostMapping("/clear")
    public ResponseEntity<ApiResponse<Void>> deleteAll(@AuthenticationPrincipal Jwt jwt) {
        service.deleteAll(CurrentUser.id(jwt));
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa toàn bộ lịch sử mua hàng", null));
    }
}
