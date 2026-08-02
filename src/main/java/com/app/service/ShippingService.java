package com.app.service;

import com.app.dto.ShippingResult;
import com.app.entity.ShippingFee;
import com.app.repository.ShippingFeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ShippingService {

    @Autowired
    private ShippingFeeRepository shippingFeeRepo;

    public ShippingResult calculateShipping(String province, String district, Double orderSubtotal) {
        // Ưu tiên quận/huyện trước (nếu có dữ liệu)
        ShippingFee feeRule = shippingFeeRepo
                .findFirstByProvinceAndDistrictAndIsActiveTrue(province, district)
                .orElseGet(() -> shippingFeeRepo
                        .findFirstByProvinceAndIsActiveTrue(province)
                        .orElseGet(() -> shippingFeeRepo
                                .findFirstByProvinceAndIsActiveTrue("Tỉnh khác")
                                .orElseThrow(() -> new RuntimeException("Không tìm thấy quy tắc phí ship"))));

        Double shippingFee = feeRule.getFee();
        if (province != null && province.equalsIgnoreCase("Ninh Bình")) {
            // Cố định giảm 15.000đ cho Ninh Bình (không bị âm)
            shippingFee = Math.max(0.0, shippingFee - 15000.0);
        }
        if (feeRule.getFreeShipFrom() != null && orderSubtotal >= feeRule.getFreeShipFrom()) {
            shippingFee = 0.0;
        }

        return new ShippingResult(shippingFee, feeRule.getFreeShipFrom());
    }
}
