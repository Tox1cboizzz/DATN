package com.app.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.dao.ColorDAO;
import com.app.dao.ProductDAO;
import com.app.entity.Color;
import com.app.service.ColorService;

@Service
public class ColorServiceImpl implements ColorService {

    @Autowired
    ColorDAO cdao;

    @Autowired
    ProductDAO pdao;

    @Autowired
    com.app.dao.ProductSizeDAO productSizeDAO;

    @Override
    public List<Color> findAll() {
        return cdao.findAll();
    }

    @Override
    public Color create(Color color) {
        // Bắt buộc phải có tên màu, không được null / rỗng / toàn khoảng trắng
        if (color == null || color.getName() == null || color.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên màu, không được để trống!");
        }

        String name = color.getName().trim().replaceAll("\\s+", " ");
        if (name.length() > 50) {
            throw new IllegalArgumentException("Tên màu tối đa 50 ký tự!");
        }

        if (cdao.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Màu '" + name + "' đã tồn tại!");
        }

        // Luôn tạo mới, không cho client gửi id để ghi đè màu cũ
        Color newColor = new Color();
        newColor.setName(name);
        return cdao.save(newColor);
    }

    @Override
    public void delete(Integer id) {
        Color color = cdao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Màu sắc không tồn tại!"));

        if (pdao.existsByColor_Id(id)) {
            throw new IllegalStateException("Không thể xóa: màu này đang được gán cho sản phẩm!");
        }

        // Kiểm tra cả màu đang được dùng trực tiếp trong biến thể.
        if (productSizeDAO.existsByColor_Id(id)) {
            throw new IllegalStateException("Không thể xóa: màu này đang được sử dụng trong biến thể sản phẩm!");
        }
        cdao.delete(color);
    }

    @Override
    public List<Object[]> getAllColorsWithCount() {
        return cdao.findAllColorsWithProductCount();
    }

    @Override
    public Map<Color, Long> countProductsByColor() {
        List<Object[]> result = cdao.findAllColorsWithProductCount();
        Map<Color, Long> countMap = new HashMap<>();
        for (Object[] objects : result) {
            Color color = (Color) objects[0];
            Long count = (Long) objects[1];
            countMap.put(color, count);
        }
        return countMap;
    }
}
