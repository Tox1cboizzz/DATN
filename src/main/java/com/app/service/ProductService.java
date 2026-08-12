package com.app.service;

import java.util.List;
import java.util.Optional;

import com.app.dto.BestSellerDTO;
import com.app.entity.Product;
import com.app.entity.ProductSize;

public interface ProductService {

    List<BestSellerDTO> findBestSellingProductsWithStats();

	List<Product> findTop8ByOrderByCreateDateDesc();

	List<Product> findBestSellingProducts();

	List<ProductSize> findSizesByProductId(Integer productId);

	List<Product> findAll();

	Optional<Product> findById(Integer id);

	Product create(Product product);

	Product update(Product product);

	void delete(Integer id);

	void deleteAllProducts();

}
