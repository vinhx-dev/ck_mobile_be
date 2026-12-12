package com.example.ecom.backend.repository.history;

import com.example.ecom.backend.entity.history.PurchaseHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseHistoryRepository extends JpaRepository<PurchaseHistory, Long> {

    @Query("""
            select h from PurchaseHistory h
            where h.user.id = :userId and (:cursor is null or h.id < :cursor)
            order by h.id desc""")
    List<PurchaseHistory> findMyByCursor(@Param("userId") Long userId, @Param("cursor") Long cursor, Pageable pageable);

    Page<PurchaseHistory> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    Optional<PurchaseHistory> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("delete from PurchaseHistory h where h.user.id = :userId")
    int deleteAllByUser(@Param("userId") Long userId);
}
