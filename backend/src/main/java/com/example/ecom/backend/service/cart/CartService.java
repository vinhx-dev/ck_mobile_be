package com.example.ecom.backend.service.cart;

import com.example.ecom.backend.dto.cart.request.AddCartItemRequest;
import com.example.ecom.backend.dto.cart.request.UpdateCartItemRequest;
import com.example.ecom.backend.dto.cart.response.CartResponse;

public interface CartService {
    CartResponse getCart(Long userId);
    CartResponse addItem(Long userId, AddCartItemRequest request);
    CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request);
    CartResponse removeItem(Long userId, Long itemId);
    void clear(Long userId);
}
