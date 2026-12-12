package com.example.ecom.backend.service.admin;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.admin.response.AdminUserDetailResponse;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.entity.user.UserStatus;

import java.util.List;

public interface AdminUserService {
    PageResponse<UserResponse> search(String keyword, UserStatus status, PageParams pageParams);
    AdminUserDetailResponse getDetail(Long userId);
    UserResponse updateStatus(Long adminId, Long userId, UserStatus status);
}
