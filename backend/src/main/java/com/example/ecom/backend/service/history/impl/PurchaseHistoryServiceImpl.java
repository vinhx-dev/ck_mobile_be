package com.example.ecom.backend.service.history.impl;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.entity.history.PurchaseHistory;
import com.example.ecom.backend.dto.history.response.PurchaseHistoryResponse;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.history.PurchaseHistoryRepository;
import com.example.ecom.backend.service.history.PurchaseHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseHistoryServiceImpl implements PurchaseHistoryService {

    private final PurchaseHistoryRepository repository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseHistoryResponse> getMyHistory(Long userId, PageParams pageParams) {
        if (pageParams.isCursor()) {
            return PageResponse.ofCursor(
                    repository.findMyByCursor(userId, pageParams.cursorId(), pageParams.cursorPageable()),
                    pageParams.pageSize(), PurchaseHistory::getId, PurchaseHistoryResponse::fromEntity);
        }
        return PageResponse.ofPage(repository.findByUserIdOrderByIdDesc(userId, pageParams.offsetPageable()),
                PurchaseHistoryResponse::fromEntity);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long historyId) {
        repository.delete(repository.findByIdAndUserId(historyId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch sử mua hàng")));
    }

    @Override
    @Transactional
    public void deleteAll(Long userId) {
        repository.deleteAllByUser(userId);
    }
}
