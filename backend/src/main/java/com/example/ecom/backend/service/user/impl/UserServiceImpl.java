package com.example.ecom.backend.service.user.impl;

import com.example.ecom.backend.dto.user.request.UpdateProfileRequest;
import com.example.ecom.backend.dto.user.request.UpdateRoutineRequest;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.dto.user.response.UserStatsResponse;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.cart.CartItemRepository;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final com.example.ecom.backend.service.storage.ImageStorageService imageStorageService;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return UserResponse.fromEntity(find(userId));
    }

    @Override
    @Transactional
    public UserResponse updateAvatar(Long userId, org.springframework.web.multipart.MultipartFile file) {
        if (file == null || file.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Chưa chọn ảnh");
        User user = find(userId);
        user.setAvatar(imageStorageService.upload(file, "avatars"));
        return UserResponse.fromEntity(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = find(userId);
        if (request.fullName() != null) {
            if (request.fullName().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Họ tên không được để trống");
            }
            user.setFullName(request.fullName().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        if (request.address() != null) {
            user.setAddress(request.address().isBlank() ? null : request.address().trim());
        }
        return UserResponse.fromEntity(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Object> getRoutine(Long userId) {
        List<Object> routine = find(userId).getRoutine();
        return routine == null ? List.of() : routine;
    }

    @Override
    @Transactional
    public List<Object> saveRoutine(Long userId, UpdateRoutineRequest request) {
        User user = find(userId);
        user.setRoutine(new ArrayList<>(request.routine()));
        User saved = userRepository.saveAndFlush(user);
        return saved.getRoutine() == null ? List.of() : saved.getRoutine();
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatsResponse getStats(Long userId) {
        find(userId);
        return new UserStatsResponse(
                orderRepository.sumTotalByUserAndStatus(userId, OrderStatus.DELIVERED),
                orderRepository.countByUserIdAndStatus(userId, OrderStatus.DELIVERED),
                cartItemRepository.countByUserId(userId),
                orderRepository.countByUserIdAndStatus(userId, OrderStatus.SHIPPING),
                orderRepository.countByUserIdAndStatus(userId, OrderStatus.PENDING));
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy thông tin người dùng"));
    }
}
