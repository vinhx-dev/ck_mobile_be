package com.example.ecom.backend.service.product;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.product.request.ProductRequest;
import com.example.ecom.backend.dto.product.response.ProductDetailResponse;
import com.example.ecom.backend.dto.product.response.ProductResponse;
import com.example.ecom.backend.dto.product.response.ProductSummaryResponse;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductService {

    // Người dùng & Admin
    PageResponse<ProductSummaryResponse> search(String keyword, List<Long> categoryIds, PageParams pageParams);

    ProductDetailResponse getDetail(Long id);

    // Admin
    ProductResponse create(ProductRequest request, List<MultipartFile> images);

    ProductResponse update(Long id, ProductRequest request, List<MultipartFile> images);

    void delete(Long id);
}
