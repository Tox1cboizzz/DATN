package com.app.dao;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.app.entity.Order;

@Repository
public interface OrderDAO extends JpaRepository<Order, Long> {

    boolean existsByAccount_Username(String username);


    // Lấy danh sách đơn hàng (mới nhất lên đầu)
    List<Order> findAllByOrderByIdDesc();

    // Thống kê đơn hàng theo trạng thái
    @Query("SELECT o.status, COUNT(o) as count FROM Order o GROUP BY o.status")
    List<Object[]> getOrderCountByStatus();

    // Tìm đơn hàng theo username + trạng thái
    @Query("SELECT o FROM Order o WHERE o.account.username = ?1 AND o.status = ?2 ORDER BY o.id DESC")
    List<Order> findByUsername(String username, String status);

    // ✅ Tổng doanh thu & số đơn trong ngày (bao gồm cả bán tại quầy)
    @Query(value = """
            SELECT
                ISNULL(SUM(o.total_amount), 0) AS totalAmount,
                COUNT(o.id) AS orderCount
            FROM orders o
            WHERE CAST(o.create_date AS DATE) = CAST(GETDATE() AS DATE)
            """, nativeQuery = true)
    Object totalAmountCurrentDay();

    // ✅ Doanh thu theo khoảng thời gian (phục vụ biểu đồ)
    @Query(value = """
            SELECT
                CAST(o.create_date AS DATE) AS date,
                SUM(o.total_amount) AS totalAmount
            FROM orders o
            WHERE o.create_date BETWEEN ?1 AND ?2
            GROUP BY CAST(o.create_date AS DATE)
            ORDER BY CAST(o.create_date AS DATE)
            """, nativeQuery = true)
    List<Object[]> getRevenueByDateRange(Date startDate, Date endDate);

    // Tìm đơn hàng theo id dạng chuỗi
    @Query("SELECT o FROM Order o WHERE CAST(o.id AS string) LIKE CONCAT(?1, '%')")
    List<Order> findByIdLike(String id);

    // Lọc đơn hàng theo khoảng thời gian
    List<Order> findByCreateDateBetween(Date from, Date to);

    // Lọc theo trạng thái
    List<Order> findByStatus(String status);

}
