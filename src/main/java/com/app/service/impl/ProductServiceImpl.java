package com.app.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.app.dao.ProductSizeDAO;
import com.app.dto.BestSellerDTO;
import com.app.dto.TopRatedDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.app.dao.ProductDAO;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import com.app.service.ProductService;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    jakarta.persistence.EntityManager em;

    @Autowired
    ProductDAO pdao;

    @Autowired
    ProductSizeDAO productSizeDAO;

    @Override
    public List<Product> findNewArrivals() {
        return pdao.findTop8ByAvailableTrueOrAvailableIsNullOrderByCreateDateDesc(
                PageRequest.of(0, 8)
        );
    }
    @Override
    public List<ProductSize> findSizesByProductId(Integer productId) {
        return pdao.findSizesByProductId(productId);
    }

    @Override
    public List<Product> findBestSellingProducts() {
        return pdao.findBestSellingProducts();
    }

    @Override
    public List<Product> findAll() {
        // TODO Auto-generated method stub
        return pdao.findAll();
    }

    @Override
    public Optional<Product> findById(Integer id) {
        // TODO Auto-generated method stub
        return pdao.findById(id);
    }

    @Override
    public Product create(Product product) {
        // TODO Auto-generated method stub
        return pdao.save(product);
    }

    @Override
    public Product update(Product product) {
        // TODO Auto-generated method stub
        return pdao.save(product);
    }

    @Override
    @Transactional
    public void delete(Integer id) {

        // Kiểm tra sản phẩm tồn tại
        Product product = pdao.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm!"));

        // Kiểm tra ràng buộc đơn hàng và đánh giá
        boolean hasOrders = pdao.existsInOrderDetails(id);
        boolean hasFeedbacks = pdao.existsInFeedbacks(id);

        if (hasOrders || hasFeedbacks) {

            // Đã có dữ liệu liên quan -> Xóa mềm
            product.setAvailable(false);
            pdao.save(product);

        } else {

            // Chưa có dữ liệu liên quan -> Xóa cứng
            productSizeDAO.deleteByProductId(id);
            pdao.delete(product);
        }
    }

    @Override
    @Transactional
    public void deleteAllProducts() {
        em.createNativeQuery("DELETE FROM feedBacks").executeUpdate();
        em.createNativeQuery("DELETE FROM orderDetails").executeUpdate();
        em.createNativeQuery("DELETE FROM product_size").executeUpdate();
        em.createNativeQuery("DELETE FROM products").executeUpdate();
    }

    @Override
    public List<BestSellerDTO> findBestSellingProductsWithStats() {
        List<Object[]> rows = pdao.findBestSellingProductsWithStats();
        return rows.stream()
                .map(row -> new BestSellerDTO(
                        (Product) row[0],
                        (Long) row[1],
                        (Long) row[2]
                ))
                .limit(8)
                .collect(Collectors.toList());
    }

    @Override
    public List<TopRatedDTO> findTopRatedProducts(int limit) {
        List<Object[]> rows = pdao.findTopRatedProductsWithStats(PageRequest.of(0, limit));
        return rows.stream()
                .map(row -> new TopRatedDTO(
                        (Product) row[0],
                        row[1] == null ? 0D : ((Number) row[1]).doubleValue(),
                        ((Number) row[2]).longValue()
                ))
                .collect(Collectors.toList());
    }

}
