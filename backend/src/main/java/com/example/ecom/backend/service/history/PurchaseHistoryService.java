package com.example.ecom.backend.service.history;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.history.response.PurchaseHistoryResponse;

import java.util.List;

public interface PurchaseHistoryService {
    PageResponse<PurchaseHistoryResponse> getMyHistory(Long userId, PageParams pageParams);
    void delete(Long userId, Long historyId);
    void deleteAll(Long userId);
}
