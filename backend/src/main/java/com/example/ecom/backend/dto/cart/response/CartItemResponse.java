package com.example.ecom.backend.dto.cart.response;

import com.example.ecom.backend.entity.cart.CartItem;
import com.example.ecom.backend.entity.product.Product;

import java.math.BigDecimal;

/** totalPrice = giá hiện tại x số lượng; stock = tồn kho hiện tại của sản phẩm. */
public record CartItemResponse(
        Long id,
        Long productId,
        String name,
        String image,
        String size,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal totalPrice,
        Integer stock
) {
    public static CartItemResponse fromEntity(CartItem item) {
        Product p = item.getProduct();
        return new CartItemResponse(item.getId(), p.getId(), p.getName(), p.getMainImage(), item.getSize(),
                p.getPrice(), item.getQuantity(), p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())), p.getQuantity());
    }
}
