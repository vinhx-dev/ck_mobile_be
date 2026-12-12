package com.example.ecom.backend.service.category.impl;

import com.example.ecom.backend.dto.category.request.CategoryRequest;
import com.example.ecom.backend.dto.category.response.CategoryResponse;
import com.example.ecom.backend.entity.category.Category;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.category.CategoryRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.service.category.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.example.ecom.backend.service.storage.ImageStorageService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::fromEntity).toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request, MultipartFile image) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại");
        }
        String uploadedUrl = imageStorageService.upload(image, "categories");
        Category category = Category.builder().name(name)
                .image(uploadedUrl != null ? uploadedUrl : blankToNull(request.image())).build();
        return CategoryResponse.fromEntity(categoryRepository.saveAndFlush(category));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, MultipartFile image) {
        Category category = find(id);
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại");
        }
        category.setName(name);
        String uploadedUrl = imageStorageService.upload(image, "categories");
        if (uploadedUrl != null) {
            category.setImage(uploadedUrl);
        } else if (request.image() != null) {
            category.setImage(blankToNull(request.image()));
        }
        return CategoryResponse.fromEntity(categoryRepository.saveAndFlush(category));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = find(id);
        productRepository.clearCategory(id);
        categoryRepository.delete(category);
    }

    private Category find(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
