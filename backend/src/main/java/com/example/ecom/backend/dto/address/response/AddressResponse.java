package com.example.ecom.backend.dto.address.response;

import com.example.ecom.backend.entity.address.UserAddress;

public record AddressResponse(Long id, String label, String receiverName, String receiverPhone, String address,
                              Double latitude, Double longitude, boolean isDefault) {
    public static AddressResponse fromEntity(UserAddress a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getReceiverName(), a.getReceiverPhone(), a.getAddress(),
                a.getLatitude(), a.getLongitude(), a.isDefaultAddress());
    }
}
