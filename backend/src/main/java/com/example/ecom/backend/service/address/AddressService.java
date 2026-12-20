package com.example.ecom.backend.service.address;

import com.example.ecom.backend.dto.address.request.AddressRequest;
import com.example.ecom.backend.dto.address.response.AddressResponse;
import com.example.ecom.backend.entity.address.UserAddress;

import java.util.List;
import java.util.Optional;

public interface AddressService {

    List<AddressResponse> list(Long userId);

    AddressResponse create(Long userId, AddressRequest request);

    AddressResponse update(Long userId, Long id, AddressRequest request);

    void delete(Long userId, Long id);

    AddressResponse setDefault(Long userId, Long id);

    /** Dùng khi đặt hàng. */
    UserAddress find(Long userId, Long id);

    Optional<UserAddress> findDefault(Long userId);
}
