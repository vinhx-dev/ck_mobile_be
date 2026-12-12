package com.example.ecom.backend.repository.cart;

import com.example.ecom.backend.entity.cart.CartItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = "product")
    List<CartItem> findAllByUserIdOrderByIdDesc(Long userId);

    @EntityGraph(attributePaths = "product")
    Optional<CartItem> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    @Modifying
    @Query("delete from CartItem c where c.user.id = :userId")
    int deleteAllByUser(@Param("userId") Long userId);
}
