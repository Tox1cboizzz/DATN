package com.app.dao;

import java.util.List;
import java.util.Optional;

import com.app.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;

import com.app.entity.ProductSize;

@Repository
public interface ProductSizeDAO extends JpaRepository<ProductSize, Integer> {
  boolean existsByColor_Id(Integer colorId);
  @Query("SELECT p FROM ProductSize p WHERE p.product.id = ?1 ORDER BY p.size ASC")
  List<ProductSize> findByProductId(Long productId);

  Optional<ProductSize> findFirstByProductId(Integer productId);
  Optional<ProductSize> findByProductIdAndSize(Long productId, String size);

   @Modifying
    @Transactional
    @Query("UPDATE ProductSize ps SET ps.quantity = ps.quantity - :qty " +
           "WHERE ps.product.id = :productId AND ps.size = :size")
    void updateQuantityAfterOrder(@Param("productId") Integer productId,
                                  @Param("size") String size,
                                  @Param("qty") Integer qty);

    Optional<ProductSize> findByProductAndSize(Product product, String size);

    @Modifying
    @Transactional
    @Query("DELETE FROM ProductSize ps WHERE ps.product.id = :productId")
    void deleteByProductId(@Param("productId") Integer productId);
  
}


