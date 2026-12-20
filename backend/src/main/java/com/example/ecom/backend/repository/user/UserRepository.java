package com.example.ecom.backend.repository.user;

import com.example.ecom.backend.entity.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.ecom.backend.entity.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA tự sinh code triển khai lúc chạy:
 * save, findById, findAll, deleteById... có sẵn từ JpaRepository;
 * các hàm bên dưới được sinh SQL dựa theo tên hàm.
 * Email truyền vào phải được chuẩn hóa (trim + lowercase) ở service.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByStatus(com.example.ecom.backend.entity.user.UserStatus status);

    long countByCreatedAtGreaterThanEqual(java.time.LocalDateTime from);

    /** Admin: tìm theo email/họ tên/SĐT, lọc trạng thái (null = bỏ qua). */
    String ADMIN_WHERE = """
            from User u
            where (:status is null or u.status = :status)
              and (:keyword = '' or lower(u.email) like concat('%', :keyword, '%')
                   or cast(function('unaccent', lower(u.fullName)) as String) like concat('%', cast(function('unaccent', :keyword) as String), '%')
                   or u.phone like concat('%', :keyword, '%'))
            """;

    @Query("select u " + ADMIN_WHERE + " and (:cursor is null or u.id < :cursor) order by u.id desc")
    List<User> searchForAdminByCursor(@Param("keyword") String keyword, @Param("status") UserStatus status,
                                      @Param("cursor") Long cursor, Pageable pageable);

    @Query(value = "select u " + ADMIN_WHERE + " order by u.id desc", countQuery = "select count(u) " + ADMIN_WHERE)
    Page<User> searchForAdminByOffset(@Param("keyword") String keyword, @Param("status") UserStatus status,
                                      Pageable pageable);
}
