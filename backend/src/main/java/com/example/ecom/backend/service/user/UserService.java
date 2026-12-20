package com.example.ecom.backend.service.user;

import com.example.ecom.backend.dto.user.request.UpdateProfileRequest;
import com.example.ecom.backend.dto.user.request.UpdateRoutineRequest;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.dto.user.response.UserStatsResponse;

import java.util.List;

public interface UserService {
    UserResponse getProfile(Long userId);
    UserResponse updateAvatar(Long userId, org.springframework.web.multipart.MultipartFile file);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
    List<Object> getRoutine(Long userId);
    List<Object> saveRoutine(Long userId, UpdateRoutineRequest request);
    UserStatsResponse getStats(Long userId);
}
