package com.example.ecom.backend.dto.category.response;

import com.example.ecom.backend.entity.category.Category;

public record CategoryResponse(Long id, String name, String image) {
    public static CategoryResponse fromEntity(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getImage());
    }
}
