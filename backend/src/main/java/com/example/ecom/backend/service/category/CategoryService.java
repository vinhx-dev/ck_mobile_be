package com.example.ecom.backend.service.category;

import com.example.ecom.backend.dto.category.request.CategoryRequest;
import com.example.ecom.backend.dto.category.response.CategoryResponse;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getAll();
    CategoryResponse create(CategoryRequest request, MultipartFile image);
    CategoryResponse update(Long id, CategoryRequest request, MultipartFile image);
    void delete(Long id);
}
