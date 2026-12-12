package com.example.ecom.backend.service.admin.impl;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.admin.response.*;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.user.UserStatus;
import com.example.ecom.backend.repository.category.CategoryRepository;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.admin.AdminStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminStatsServiceImpl implements AdminStatsService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        long totalOrders = 0;
        for (OrderStatus s : OrderStatus.values()) {
            long c = orderRepository.countByStatus(s);
            byStatus.put(s.name(), c);
            totalOrders += c;
        }
        return new DashboardResponse(
                orderRepository.sumTotalByStatus(OrderStatus.DELIVERED),
                orderRepository.sumRevenueBetween(startOfToday, startOfTomorrow),
                orderRepository.sumRevenueBetween(startOfMonth, startOfTomorrow),
                totalOrders,
                byStatus,
                userRepository.count(),
                userRepository.countByStatus(UserStatus.ACTIVE),
                userRepository.countByStatus(UserStatus.BLOCKED),
                userRepository.countByCreatedAtGreaterThanEqual(startOfMonth),
                productRepository.count(),
                productRepository.countByQuantity(0),
                categoryRepository.count());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopProductResponse> topProducts(int limit) {
        int n = Math.max(1, Math.min(limit, 50));
        return productRepository.findTop50ByOrderBySoldCountDescIdDesc().stream()
                .limit(n).map(TopProductResponse::fromEntity).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopProductResponse> lowStock(int threshold, PageParams pageParams) {
        // Sắp xếp theo số lượng nên chỉ hỗ trợ offset.
        return PageResponse.ofPage(productRepository.findByQuantityLessThanEqualOrderByQuantityAscIdAsc(
                Math.max(0, threshold), pageParams.requireOffset().offsetPageable()), TopProductResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryStatResponse> categories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(c -> new CategoryStatResponse(c.getId(), c.getName(), c.getImage(),
                        productRepository.countByCategoryId(c.getId())))
                .toList();
    }
}
