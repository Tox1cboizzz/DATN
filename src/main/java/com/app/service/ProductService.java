package com.app.service;

import java.util.List;
import java.util.Optional;

import com.app.dto.BestSellerDTO;
import com.app.dto.TopRatedDTO;
import com.app.entity.Product;
import com.app.entity.ProductSize;

public interface ProductService {
    List<Product> findNewArrivals();

    List<BestSellerDTO> findBestSellingProductsWithStats();

    List<TopRatedDTO> findTopRatedProducts(int limit);


    List<Product> findBestSellingProducts();

    List<ProductSize> findSizesByProductId(Integer productId);

    List<Product> findAll();

    Optional<Product> findById(Integer id);

    Product create(Product product);

    Product update(Product product);

    boolean delete(Integer id);   // true = xóa hẳn, false = chỉ ẩn (đã có đơn/đánh giá)

    void deleteAllProducts();

}
