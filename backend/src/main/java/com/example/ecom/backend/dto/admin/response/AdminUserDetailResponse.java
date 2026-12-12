package com.example.ecom.backend.dto.admin.response;

import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.dto.user.response.UserStatsResponse;

public record AdminUserDetailResponse(UserResponse user, UserStatsResponse stats) {
}
