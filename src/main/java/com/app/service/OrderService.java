package com.app.service;

import java.util.Date;
import java.util.List;

import com.app.entity.Order;
import com.app.entity.OrderDetail;
import com.fasterxml.jackson.databind.JsonNode;

public interface OrderService {

    Order create(JsonNode orderData);

    Order findById(Long id);

    List<Order> findAll();

    List<Order> findByUsername(String username, String status);

    Object getTotalAmountCurrentDay();

    Integer totalProductSold();

    List<Object[]> top5ProductAWeek();

    List<OrderDetail> getOrderDetail(Long orderId);

    List<Object[]> getRevenueForAWeek(Date start, Date end);

    void updatePaymentStatus(Long orderId, boolean paid);

    void subtractStock(Order order);
}