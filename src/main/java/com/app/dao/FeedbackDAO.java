package com.app.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.app.entity.FeedBacks;

@Repository
public interface FeedbackDAO extends JpaRepository<FeedBacks, Integer>{

  @Query("SELECT f FROM FeedBacks f JOIN FETCH f.account WHERE f.product.id = ?1")
  List<FeedBacks> findByProductId(int productId);

  @Query("SELECT AVG(r.star) FROM FeedBacks r WHERE r.product.id = :productId")
  Optional<Double> calculateAverageRating(@Param("productId") Integer productId);

  @Query("SELECT f.product.id, COUNT(f) FROM FeedBacks f GROUP BY f.product.id")
  List<Object[]> countReviewsByProduct();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM FeedBacks f WHERE f.account.username = :username")
    void deleteAllByUsername(@Param("username") String username);
}
