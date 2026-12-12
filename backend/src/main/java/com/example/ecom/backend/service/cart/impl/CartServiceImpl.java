package com.example.ecom.backend.service.cart.impl;

import com.example.ecom.backend.dto.cart.request.AddCartItemRequest;
import com.example.ecom.backend.dto.cart.request.UpdateCartItemRequest;
import com.example.ecom.backend.dto.cart.response.CartItemResponse;
import com.example.ecom.backend.dto.cart.response.CartResponse;
import com.example.ecom.backend.entity.cart.CartItem;
import com.example.ecom.backend.entity.product.Product;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.cart.CartItemRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.cart.CartService;
import com.example.ecom.backend.service.product.ProductSizes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final int MAX_QUANTITY = 1000;

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        return CartResponse.of(cartItemRepository.findAllByUserIdOrderByIdDesc(userId).stream()
                .map(CartItemResponse::fromEntity).toList());
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        String size = ProductSizes.resolve(product, request.size());

        // Cùng sản phẩm + cùng size thì cộng dồn số lượng.
        CartItem item = cartItemRepository.findAllByUserIdOrderByIdDesc(userId).stream()
                .filter(c -> c.getProduct().getId().equals(product.getId()) && Objects.equals(c.getSize(), size))
                .findFirst()
                .orElseGet(() -> CartItem.builder()
                        .user(userRepository.getReferenceById(userId))
                        .product(product)
                        .size(size)
                        .quantity(0)
                        .build());
        int quantity = item.getQuantity() + request.quantity();
        checkQuantity(product, quantity);
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Override
    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        CartItem item = findItem(userId, itemId);
        if (request.size() != null) {
            item.setSize(ProductSizes.resolve(item.getProduct(), request.size()));
        }
        if (request.quantity() != null) {
            checkQuantity(item.getProduct(), request.quantity());
            item.setQuantity(request.quantity());
        }
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        cartItemRepository.delete(findItem(userId, itemId));
        cartItemRepository.flush();
        return getCart(userId);
    }

    @Override
    @Transactional
    public void clear(Long userId) {
        cartItemRepository.deleteAllByUser(userId);
    }

    private CartItem findItem(Long userId, Long itemId) {
        return cartItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));
    }

    private static void checkQuantity(Product product, int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Số lượng tối đa là " + MAX_QUANTITY);
        }
        if (quantity > product.getQuantity()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ còn " + product.getQuantity() + " sản phẩm trong kho");
        }
    }
}
