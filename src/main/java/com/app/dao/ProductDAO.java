package com.app.dao;

import java.util.List;

import com.app.dto.ProductTableDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.app.entity.Category;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;


@Repository
public interface ProductDAO extends JpaRepository<Product, Integer> {
    boolean existsByColor_Id(Integer colorId);
    @Query("""
    SELECT p FROM Product p
    WHERE p.available = true OR p.available IS NULL
    ORDER BY p.createDate DESC
""")
    List<Product> findTop8ByAvailableTrueOrAvailableIsNullOrderByCreateDateDesc(Pageable pageable);

    @Query("SELECT p, SUM(od.quantity), " +
            "(SELECT COUNT(f) FROM FeedBacks f WHERE f.product = p) " +
            "FROM Product p JOIN OrderDetail od ON p.id = od.product.id " +
            "GROUP BY p ORDER BY SUM(od.quantity) DESC")
    List<Object[]> findBestSellingProductsWithStats();

    @Query("SELECT p FROM Product p JOIN OrderDetail od ON p.id = od.product.id " +
            "GROUP BY p ORDER BY SUM(od.quantity) DESC")
    List<Product> findBestSellingProducts();

    @Query("SELECT p FROM Product p WHERE p.price BETWEEN ?1 AND ?2")
    Page<Product> findByPriceRange(Double fromPrice, Double toPrice, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.price BETWEEN ?1 AND ?2 AND p.category.id IN ?3")
    Page<Product> findByPriceRangeAndCategoryIds(Double fromPrice, Double toPrice, List<Integer> categoryIds,
                                                 Pageable pageable);

    Long countByCategoryId(Integer categoryId);

    Page<Product> findByCategoryId(Integer categoryId, Pageable pageable);

    @Query(value = "select p from Product p where p.name like ?1")
    Page<Product> findByName(String name, Pageable pageable);

    Page<Product> findByPriceBetween(double minPrice, double maxPrice, Pageable pageable);

    Page<Product> findByPriceBetweenAndCategoryIn(double minPrice, double maxPrice, List<Category> categories,
                                                  Pageable pageable);

    @Query("SELECT p.category.id, p.category.name, COUNT(p) FROM Product p GROUP BY p.category.id, p.category.name")
    List<Object[]> countProductsByCategory();

    @Query("SELECT ps FROM ProductSize ps WHERE ps.product.id = ?1")
    List<ProductSize> findSizesByProductId(Integer productId);

    @Query("""
                            SELECT
                                p.id AS id,
                                p.image AS image,
                                p.image1 AS image1,
                                p.image2 AS image2,
                                p.image3 AS image3,
                                COALESCE(SUM(ps.quantity), 0) AS totalQuantity,
                                p.name AS name,
                                b.name AS brandName,
                                b.id AS brandId,
                                c.name AS colorName,
                                c.id AS colorId,
                                cat.name AS categoryName,
                                cat.id AS categoryId,
                                COALESCE(MIN(NULLIF(ps.price, 0.0)), p.price, 0.0) AS price,
                                p.discountRate AS discountRate,
                                p.description AS description,
                                p.available AS available,
                                p.createDate AS createDate
                            FROM Product p
                            LEFT JOIN p.productSizes ps
                            LEFT JOIN p.brand b
                            LEFT JOIN p.color c
                            LEFT JOIN p.category cat
                            GROUP BY
                                p.id, p.image, p.image1, p.image2, p.image3, p.name,
                                b.name, b.id, c.name, c.id, cat.name, cat.id,
                                p.price, p.discountRate, p.description, p.available, p.createDate
                        """)
    Page<ProductTableDTO> findAllForTable(Pageable pageable);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("UPDATE Product p SET p.discountRate = :rate")
    void updateGlobalDiscount(@org.springframework.data.repository.query.Param("rate") java.math.BigDecimal rate);

    // Sản phẩm được đánh giá cao: điểm TB >= 4 sao và có tối thiểu 5 đánh giá, xếp theo điểm sao TB
    @Query("SELECT p, AVG(f.star), COUNT(f) FROM FeedBacks f JOIN f.product p " +
            "WHERE p.available = true OR p.available IS NULL " +
            "GROUP BY p HAVING AVG(f.star) >= 4.0 AND COUNT(f) >= 5 " +
            "ORDER BY AVG(f.star) DESC, COUNT(f) DESC, p.createDate DESC")
    List<Object[]> findTopRatedProductsWithStats(Pageable pageable);

    @Query("SELECT od.product.id, SUM(od.quantity) FROM OrderDetail od GROUP BY od.product.id")
    List<Object[]> countSoldByProduct();

    // Kiểm tra tên sản phẩm đã tồn tại trong cùng thương hiệu chưa
    boolean existsByNameIgnoreCaseAndBrand_Id(String name, Integer brandId);

    // Kiểm tra khi cập nhật, bỏ qua chính sản phẩm đang sửa
    boolean existsByNameIgnoreCaseAndBrand_IdAndIdNot(
            String name, Integer brandId, Integer id);

    // Kiểm tra sản phẩm đã xuất hiện trong đơn hàng chưa
    @Query("""
    SELECT CASE WHEN COUNT(od) > 0 THEN true ELSE false END
    FROM OrderDetail od
    WHERE od.product.id = :productId
""")
    boolean existsInOrderDetails(@Param("productId") Integer productId);


    // Kiểm tra sản phẩm đã có đánh giá chưa
    @Query("""
    SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END
    FROM FeedBacks f
    WHERE f.product.id = :productId
""")
    boolean existsInFeedbacks(@Param("productId") Integer productId);
}
