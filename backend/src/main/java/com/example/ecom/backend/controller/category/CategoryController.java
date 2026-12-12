package com.example.ecom.backend.controller.category;

import com.example.ecom.backend.dto.category.request.CategoryRequest;
import com.example.ecom.backend.dto.category.response.CategoryResponse;
import com.example.ecom.backend.service.category.CategoryService;
import com.example.ecom.backend.dto.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** GET: người dùng đã đăng nhập; POST: ROLE_ADMIN (cấu hình ở SecurityConfig). */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(categoryService.getAll()));
    }

    /** JSON thuần (không có ảnh). */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm danh mục thành công", categoryService.create(request, null)));
    }

    /** multipart/form-data: part "data" (JSON CategoryRequest) + part "image" (file, tùy chọn). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CategoryResponse>> createMultipart(
            @Valid @RequestPart("data") CategoryRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm danh mục thành công", categoryService.create(request, image)));
    }

    @PostMapping(value = "/{id:\\d{1,18}}/update", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<CategoryResponse>> update(@PathVariable Long id,
                                                              @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật danh mục thành công", categoryService.update(id, request, null)));
    }

    @PostMapping(value = "/{id:\\d{1,18}}/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CategoryResponse>> updateMultipart(
            @PathVariable Long id,
            @Valid @RequestPart("data") CategoryRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật danh mục thành công", categoryService.update(id, request, image)));
    }

    @PostMapping("/{id:\\d{1,18}}/delete")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa danh mục thành công", null));
    }
}
