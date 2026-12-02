package com.app.service.impl;

import com.app.dao.OrderDetailDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.dao.ColorDAO;
import com.app.dao.ProductSizeDAO;
import com.app.entity.ProductSize;
import com.app.service.ProductSizeService;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductSizeServiceImpl implements ProductSizeService {
    @Autowired
    ProductSizeDAO pzdao;

    @Autowired
    ColorDAO colorDAO;

    private void validateColor(ProductSize productSize) {
        if (productSize == null || productSize.getColor() == null
                || productSize.getColor().getId() == null) {
            throw new IllegalArgumentException("Vui lòng chọn màu sắc cho biến thể!");
        }

        if (!colorDAO.existsById(productSize.getColor().getId())) {
            throw new IllegalArgumentException("Màu sắc không tồn tại!");
        }
    }

    @Override
    public ProductSize create(ProductSize productSize) {
        validateColor(productSize);
        return pzdao.save(productSize);
    }

    @Override
    public ProductSize update(ProductSize productSize) {
        validateColor(productSize);
        if (productSize.getId() == null || !pzdao.existsById(productSize.getId())) {
            throw new IllegalArgumentException("Biến thể không tồn tại!");
        }
        return pzdao.save(productSize);
    }
    @Autowired
    OrderDetailDAO orderDetailDAO;

    @Override
    public void delete(Integer id) {
        ProductSize ps = pzdao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Biến thể không tồn tại!"));

        if (ps.getProduct() != null) {
            List<String> labels = new ArrayList<>();
            labels.add(ps.getSize());
            if (ps.getColor() != null && ps.getColor().getName() != null) {
                labels.add(ps.getColor().getName() + " - " + ps.getSize());
            }
            long active = orderDetailDAO.countByVariantInOrderStatuses(
                    ps.getProduct().getId(), labels,
                    List.of("Đã đặt", "Đã xác nhận", "Đang giao"));
            if (active > 0) {
                throw new IllegalStateException("Không thể xóa: biến thể này đang nằm trong " + active
                        + " đơn hàng chưa hoàn tất (Đã đặt / Đã xác nhận / Đang giao)!");
            }
        }
        pzdao.delete(ps);
    }
}
