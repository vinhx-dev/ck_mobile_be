package com.example.ecom.backend.repository.product;

import com.example.ecom.backend.entity.product.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** keyword đã lowercase ('' = bỏ qua), so khớp không phân biệt dấu; allCategories = true thì bỏ qua categoryIds. */
    String SEARCH_WHERE = """
            where (:keyword = '' or cast(function('unaccent', lower(p.name)) as String) like concat('%', cast(function('unaccent', :keyword) as String), '%'))
              and (:allCategories = true or p.category.id in :categoryIds)
            """;

    /** Nạp luôn danh mục (fetch join) để trả categoryName mà không phát sinh 1 query/dòng. */
    String SEARCH_SELECT = "select p from Product p left join fetch p.category ";

    @Query(SEARCH_SELECT + SEARCH_WHERE + " and (:cursor is null or p.id < :cursor) order by p.id desc")
    List<Product> searchByCursor(@Param("keyword") String keyword,
                                 @Param("allCategories") boolean allCategories,
                                 @Param("categoryIds") List<Long> categoryIds,
                                 @Param("cursor") Long cursor,
                                 Pageable pageable);

    @Query(value = SEARCH_SELECT + SEARCH_WHERE + " order by p.id desc",
            countQuery = "select count(p) from Product p " + SEARCH_WHERE)
    Page<Product> searchByOffset(@Param("keyword") String keyword,
                                 @Param("allCategories") boolean allCategories,
                                 @Param("categoryIds") List<Long> categoryIds,
                                 Pageable pageable);

    /** Khóa dòng khi trừ/hoàn kho để tránh bán quá số lượng khi mua đồng thời. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    Page<Product> findByQuantityLessThanEqualOrderByQuantityAscIdAsc(int threshold, Pageable pageable);

    List<Product> findTop50ByOrderBySoldCountDescIdDesc();

    long countByQuantity(int quantity);

    long countByCategoryId(Long categoryId);

    @Modifying
    @Query("update Product p set p.category = null where p.category.id = :categoryId")
    int clearCategory(@Param("categoryId") Long categoryId);
}
