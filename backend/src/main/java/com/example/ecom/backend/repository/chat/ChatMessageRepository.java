package com.example.ecom.backend.repository.chat;

import com.example.ecom.backend.entity.chat.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** Tin mới nhất trước; beforeId = null lấy từ đầu. */
    @Query("select m from ChatMessage m where m.customer.id = :customerId and (:beforeId is null or m.id < :beforeId) order by m.id desc")
    List<ChatMessage> findPage(@Param("customerId") Long customerId, @Param("beforeId") Long beforeId, Pageable pageable);

    long countByCustomerIdAndFromAdminAndReadAtIsNull(Long customerId, boolean fromAdmin);

    long countByFromAdminFalseAndReadAtIsNull();

    @Modifying
    @Query("update ChatMessage m set m.readAt = :now where m.customer.id = :customerId and m.fromAdmin = :fromAdmin and m.readAt is null")
    int markRead(@Param("customerId") Long customerId, @Param("fromAdmin") boolean fromAdmin, @Param("now") LocalDateTime now);

    /** Tin cuối cùng của mỗi cuộc trò chuyện, cuộc mới nhất trước. */
    @Query("select m from ChatMessage m where m.id in (select max(x.id) from ChatMessage x group by x.customer.id) order by m.id desc")
    List<ChatMessage> findLatestPerCustomer();
}
