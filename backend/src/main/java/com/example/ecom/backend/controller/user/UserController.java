package com.example.ecom.backend.controller.user;

import com.example.ecom.backend.dto.user.request.UpdateProfileRequest;
import com.example.ecom.backend.dto.user.request.UpdateRoutineRequest;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.dto.user.response.UserStatsResponse;
import com.example.ecom.backend.service.user.UserService;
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
@RequestMapping("/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<UserResponse>> profile(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(CurrentUser.id(jwt))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> update(@AuthenticationPrincipal Jwt jwt,
                                                          @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thông tin thành công",
                userService.updateProfile(CurrentUser.id(jwt), request)));
    }

    /** Đổi ảnh đại diện: multipart part "avatar". Email không sửa được. */
    @PostMapping(value = "/avatar", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> avatar(@AuthenticationPrincipal Jwt jwt,
                                                          @RequestPart("avatar") org.springframework.web.multipart.MultipartFile avatar) {
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật ảnh đại diện", userService.updateAvatar(CurrentUser.id(jwt), avatar)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<UserStatsResponse>> stats(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getStats(CurrentUser.id(jwt))));
    }

    @GetMapping("/for-ai")
    public ResponseEntity<ApiResponse<List<Object>>> getRoutine(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getRoutine(CurrentUser.id(jwt))));
    }

    @PostMapping("/for-ai")
    public ResponseEntity<ApiResponse<List<Object>>> saveRoutine(@AuthenticationPrincipal Jwt jwt,
                                                                 @Valid @RequestBody UpdateRoutineRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Lưu routine thành công",
                userService.saveRoutine(CurrentUser.id(jwt), request)));
    }
}
