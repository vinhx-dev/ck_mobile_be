package com.example.ecom.backend.repository.address;

import com.example.ecom.backend.entity.address.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {

    /** Mặc định lên đầu, sau đó mới nhất trước. */
    List<UserAddress> findAllByUserIdOrderByDefaultAddressDescIdDesc(Long userId);

    Optional<UserAddress> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
