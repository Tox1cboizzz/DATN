package com.app.repository;

import com.app.entity.ShippingFee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;


public interface ShippingFeeRepository extends JpaRepository<ShippingFee, Long> {
    List<ShippingFee> findAllByOrderByProvinceAscDistrictAsc();
    // 1. Ưu tiên: tỉnh + quận + active
    Optional<ShippingFee> findFirstByProvinceAndDistrictAndIsActiveTrue(String province, String district);

    // 2. Chỉ tỉnh + active → dùng chung cho cả 2 trường hợp (tỉnh thường + "Tỉnh khác")
    Optional<ShippingFee> findFirstByProvinceAndIsActiveTrue(String province);

    // 3. (Tùy chọn) Lấy mặc định nếu không tìm thấy gì
    Optional<ShippingFee> findFirstByIsActiveTrue();


}