package com.app.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.dao.ColorDAO;
import com.app.dao.ProductSizeDAO;
import com.app.entity.ProductSize;
import com.app.service.ProductSizeService;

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
}
