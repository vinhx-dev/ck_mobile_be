package com.example.ecom.backend.controller.product;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.product.request.ProductRequest;
import com.example.ecom.backend.dto.product.response.ProductDetailResponse;
import com.example.ecom.backend.dto.product.response.ProductResponse;
import com.example.ecom.backend.dto.product.response.ProductSummaryResponse;
import com.example.ecom.backend.service.product.ProductService;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.exception.ApiException;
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
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/search")
    /**
     * GET /products/search?paginationType=offset|cursor&page=0&size=20&cursor=&keyword=&categoryIds=1,2
     */
    public ResponseEntity<ApiResponse<PageResponse<ProductSummaryResponse>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String categoryIds,
            PageParams pageParams) {
        return ResponseEntity.ok(ApiResponse.ok(
                productService.search(keyword, parseCategoryIds(categoryIds), pageParams)));
    }

    /** "1,2,3" -> [1,2,3]; bỏ qua phần tử rỗng/"null". */
    private static List<Long> parseCategoryIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return java.util.Arrays.stream(raw.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty() && !"null".equalsIgnoreCase(s))
                    .map(Long::valueOf)
                    .distinct()
                    .toList();
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Id danh mục không hợp lệ");
        }
    }

    @GetMapping("/details/{id:\\d{1,18}}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> detail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getDetail(id)));
    }

    /** JSON thuần (không có ảnh). */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm sản phẩm thành công", productService.create(request, null)));
    }

    /** multipart/form-data: part "data" (JSON ProductRequest) + part "image" (một hoặc nhiều file, tùy chọn; ảnh mới nối sau các link trong data.image; ảnh đầu = ảnh đại diện). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> createMultipart(
            @Valid @RequestPart("data") ProductRequest request,
            @RequestPart(value = "image", required = false) List<MultipartFile> image) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm sản phẩm thành công", productService.create(request, image)));
    }

    @PostMapping(value = "/{id:\\d{1,18}}/update", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> update(@PathVariable Long id,
                                                             @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật sản phẩm thành công", productService.update(id, request, null)));
    }

    @PostMapping(value = "/{id:\\d{1,18}}/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateMultipart(
            @PathVariable Long id,
            @Valid @RequestPart("data") ProductRequest request,
            @RequestPart(value = "image", required = false) List<MultipartFile> image) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật sản phẩm thành công", productService.update(id, request, image)));
    }

    @PostMapping("/{id:\\d{1,18}}/delete")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa sản phẩm thành công", null));
    }
}
