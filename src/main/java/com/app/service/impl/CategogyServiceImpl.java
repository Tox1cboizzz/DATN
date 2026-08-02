package com.app.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.dao.CategoryDAO;
import com.app.dao.ProductDAO;
import com.app.entity.Category;
import com.app.service.CategoryService;

import javax.management.Query;


@Service
public class CategogyServiceImpl implements CategoryService{

	@Autowired
	CategoryDAO cdao;

	@Autowired
	ProductDAO pdao;

	@Override
	public List<Category> findAll() {
		// TODO Auto-generated method stub
		return cdao.findAll();
	}

	@Override
	public Category create(Category category) {
		return cdao.save(category);
	}

	@Override
	public List<Object[]> getAllCategoriesWithCount() {
		return cdao.findAllCategoriesWithProductCount();
	}

	@Override
	public Map<Category, Long> countProductsByCategory() {
		List<Object[]> result = cdao.findAllCategoriesWithProductCount();
		Map<Category, Long> countMap = new HashMap<>();
		for (Object[] objects : result) {
				Category category = (Category) objects[0];
				Long count = (Long) objects[1];
				countMap.put(category, count);
		}
		return countMap;
	}


	@Override
	public boolean delete(int id) {
		// Kiểm tra xem danh mục có tồn tại không
		Category category = cdao.findById(id)
				.orElseThrow(() -> new RuntimeException("Không tìm thấy danh mục với ID: " + id));

		// Kiểm tra xem danh mục có sản phẩm liên quan không
		Long productCount = cdao.countProductsByCategoryId(id);
		if (productCount > 0) {
			throw new IllegalStateException("Không thể xóa danh mục vì vẫn còn " + productCount + " sản phẩm liên quan.");
		}

		// Xóa danh mục
		cdao.delete(category);
		return true;
	}
}
