package com.example.ecom.backend.repository.order;

import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    String MY_WHERE = """
            from Order o
            where o.user.id = :userId and (:status is null or o.status = :status)
            """;

    @Query("select o " + MY_WHERE + " and (:cursor is null or o.id < :cursor) order by o.id desc")
    List<Order> findMyByCursor(@Param("userId") Long userId, @Param("status") OrderStatus status,
                               @Param("cursor") Long cursor, Pageable pageable);

    @Query(value = "select o " + MY_WHERE + " order by o.id desc", countQuery = "select count(o) " + MY_WHERE)
    Page<Order> findMyByOffset(@Param("userId") Long userId, @Param("status") OrderStatus status, Pageable pageable);

    Optional<Order> findByIdAndUserId(Long id, Long userId);

    /** Admin: lọc theo trạng thái / người dùng (tham số null = bỏ qua), kèm thông tin người đặt. */
    String ADMIN_WHERE = """
            where (:status is null or o.status = :status)
              and (:userId is null or o.user.id = :userId)
            """;

    @Query("select o from Order o join fetch o.user " + ADMIN_WHERE
            + " and (:cursor is null or o.id < :cursor) order by o.id desc")
    List<Order> searchForAdminByCursor(@Param("status") OrderStatus status, @Param("userId") Long userId,
                                       @Param("cursor") Long cursor, Pageable pageable);

    @Query(value = "select o from Order o join fetch o.user " + ADMIN_WHERE + " order by o.id desc",
            countQuery = "select count(o) from Order o " + ADMIN_WHERE)
    Page<Order> searchForAdminByOffset(@Param("status") OrderStatus status, @Param("userId") Long userId,
                                       Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Optional<Order> findWithUserById(Long id);

    long countByStatus(OrderStatus status);

    @Query("select coalesce(sum(o.totalPrice), 0) from Order o where o.status = :status")
    BigDecimal sumTotalByStatus(@Param("status") OrderStatus status);

    @Query("""
            select coalesce(sum(o.totalPrice), 0) from Order o
            where o.status = com.example.ecom.backend.entity.order.OrderStatus.DELIVERED
              and o.deliveredAt >= :from and o.deliveredAt < :to""")
    BigDecimal sumRevenueBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    long countByUserIdAndStatus(Long userId, OrderStatus status);

    @Query("select coalesce(sum(o.totalPrice), 0) from Order o where o.user.id = :userId and o.status = :status")
    BigDecimal sumTotalByUserAndStatus(@Param("userId") Long userId, @Param("status") OrderStatus status);

    /** Các đơn của 1 lần đặt hàng, khóa dòng để cập nhật thanh toán không bị ghi đè lẫn nhau. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<Order> findAllByCheckoutCodeOrderByIdAsc(String checkoutCode);

    List<Order> findAllByCheckoutCodeAndUserIdOrderByIdAsc(String checkoutCode, Long userId);
}
