package com.example.ecom.backend.service.address.impl;

import com.example.ecom.backend.dto.address.request.AddressRequest;
import com.example.ecom.backend.dto.address.response.AddressResponse;
import com.example.ecom.backend.entity.address.UserAddress;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.address.UserAddressRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.address.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private static final int MAX_ADDRESSES = 10;

    private final UserAddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long userId) {
        return all(userId).stream().map(AddressResponse::fromEntity).toList();
    }

    @Override
    @Transactional
    public AddressResponse create(Long userId, AddressRequest request) {
        if (addressRepository.countByUserId(userId) >= MAX_ADDRESSES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tối đa " + MAX_ADDRESSES + " địa chỉ");
        }
        UserAddress a = UserAddress.builder().user(userRepository.getReferenceById(userId)).build();
        apply(a, request);
        // Địa chỉ đầu tiên luôn là mặc định.
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault()) || addressRepository.countByUserId(userId) == 0;
        a = addressRepository.save(a);
        if (makeDefault) markDefault(userId, a);
        return AddressResponse.fromEntity(a);
    }

    @Override
    @Transactional
    public AddressResponse update(Long userId, Long id, AddressRequest request) {
        UserAddress a = find(userId, id);
        apply(a, request);
        if (Boolean.TRUE.equals(request.isDefault())) markDefault(userId, a);
        return AddressResponse.fromEntity(a);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        UserAddress a = find(userId, id);
        boolean wasDefault = a.isDefaultAddress();
        addressRepository.delete(a);
        addressRepository.flush();
        if (wasDefault) {
            // Chuyển mặc định sang địa chỉ mới nhất còn lại.
            all(userId).stream().findFirst().ifPresent(next -> next.setDefaultAddress(true));
        }
    }

    @Override
    @Transactional
    public AddressResponse setDefault(Long userId, Long id) {
        UserAddress a = find(userId, id);
        markDefault(userId, a);
        return AddressResponse.fromEntity(a);
    }

    @Override
    @Transactional(readOnly = true)
    public UserAddress find(Long userId, Long id) {
        return addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ"));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAddress> findDefault(Long userId) {
        return all(userId).stream().findFirst();
    }

    private List<UserAddress> all(Long userId) {
        return addressRepository.findAllByUserIdOrderByDefaultAddressDescIdDesc(userId);
    }

    private void markDefault(Long userId, UserAddress target) {
        for (UserAddress other : all(userId)) {
            other.setDefaultAddress(other.getId().equals(target.getId()));
        }
        target.setDefaultAddress(true);
    }

    private static void apply(UserAddress a, AddressRequest r) {
        a.setLabel(r.label() == null || r.label().isBlank() ? null : r.label().trim());
        a.setReceiverName(r.receiverName().trim());
        a.setReceiverPhone(r.receiverPhone().trim());
        a.setAddress(r.address().trim());
        a.setLatitude(r.latitude());
        a.setLongitude(r.longitude());
    }
}
