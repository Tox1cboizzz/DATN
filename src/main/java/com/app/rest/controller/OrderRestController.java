package com.app.rest.controller;

import java.time.LocalDate;
import java.util.*;
// import org.hibernate.mapping.List;
import com.app.dao.ProductSizeDAO;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.dao.OrderDAO;
import com.app.dao.OrderDetailDAO;
import com.app.entity.Order;
import com.app.entity.OrderDetail;
import com.app.service.OrderService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@CrossOrigin("*")
@RestController
@RequestMapping("/rest/orders")
public class OrderRestController {

	@Autowired
	OrderService orderService;

	@Autowired
	OrderDetailDAO ddao;

	@Autowired
	OrderDAO dao;
	@Autowired
	private OrderDetailDAO orderDetailDAO;
	@Autowired
	private ProductSizeDAO productSizeDAO;

	@PostMapping()
	public Order create(@RequestBody JsonNode orderData) {
		log.info(orderData.toString());
		return orderService.create(orderData);
	}

	@GetMapping("/all")
	public List<Order> getAll() {
		List<Order> o = dao.findAllByOrderByIdDesc();
		for (Order o1 : o) {
			if (o1.getAccount() != null) {
				log.info(o1.getAccount().getUsername());
			}
		}
		return o;
	}

	@GetMapping("{id}")
	public Order getOrder(@PathVariable Long id) {
		return dao.findById(id).get();
	}

	@GetMapping("findId")
	public List<Order> getOrderId(@RequestParam String id) {
		return dao.findByIdLike(id);
	}

	@GetMapping("totalAmountCurrentDay")
	public Object totalAmountCurrentDay() {
		return orderService.getTotalAmountCurrentDay();
	}

	@GetMapping("totalProductSold")
	public Integer totalProductSold() {
		return orderService.totalProductSold();
	}

	@GetMapping("top5ProductAWeek")
	public List<Object[]> getMethodName() {
		return orderService.top5ProductAWeek();
	}

	@GetMapping("detail/{id}")
	public List<OrderDetail> getOrderDetails(@PathVariable Long id) {
		log.info(id.toString());
		return orderService.getOrderDetail(id);
	}

	@GetMapping("revenueAWeek")
	public List<Object[]> getRevenueForAWeek(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date start,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date end) {
		return orderService.getRevenueForAWeek(start, end);
	}

	@PutMapping("update")
	@Transactional
	public ResponseEntity<Order> update(@RequestBody Order updatedOrder) {
		Order existingOrder = dao.findById(updatedOrder.getId())
				.orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng"));

		String oldStatus = existingOrder.getStatus();
		String newStatus = updatedOrder.getStatus();

		if (!oldStatus.equals(newStatus)) {
			if ("Đã đặt".equals(oldStatus) && ("Đã xác nhận".equals(newStatus) || "Hoàn thành".equals(newStatus)
					|| "Đang giao".equals(newStatus))) {
				subtractStock(existingOrder);
			}

			if ("Đã hủy".equals(newStatus)) {
				if ("Đã xác nhận".equals(oldStatus) || "Đang giao".equals(oldStatus)
						|| "Hoàn thành".equals(oldStatus)) {
					addBackStock(existingOrder);
				}
			}

			if ("Hoàn thành".equals(newStatus)) {
				existingOrder.setPay(true);
			}
		}

		existingOrder.setStatus(newStatus);
		return ResponseEntity.ok(dao.save(existingOrder));
	}

	@PutMapping("updateDetail")
	public OrderDetail putMethodName(@RequestBody OrderDetail orderDetail) {
		return ddao.save(orderDetail);
	}

	@GetMapping("/filter")
	public List<Order> filterOrders(
			@RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date startDate,
			@RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date endDate) {
		log.info(startDate.toString());
		return dao.findByCreateDateBetween(startDate, endDate);
	}

	@GetMapping("/stats/status")
	public List<Map<String, Object>> getStatusStats() {
		List<Object[]> results = dao.getOrderCountByStatus();
		List<Map<String, Object>> stats = new ArrayList<>();
		for (Object[] result : results) {
			Map<String, Object> stat = new HashMap<>();
			stat.put("status", result[0]);
			stat.put("count", result[1]);
			stats.add(stat);
		}
		return stats;
	}

	// TRỪ TỒN KHO THEO SIZE KHI XÁC NHẬN ĐƠN
	@Transactional
	public void subtractStock(Order order) {
		List<OrderDetail> details = orderDetailDAO.findByOrder(order);

		log.info("=== BẮT ĐẦU TRỪ TỒN KHO ĐƠN HÀNG #{} ===", order.getId());

		for (OrderDetail detail : details) {
			Long productId = Long.valueOf(detail.getProduct().getId());
			String size = detail.getSize();
			int orderQty = detail.getQuantity();

			// Lấy danh sách ProductSize của sản phẩm này, tìm cái đầu tiên trùng mã size
			// (gộp color nếu có)
			List<ProductSize> sizes = productSizeDAO.findByProductId(productId);
			ProductSize ps = sizes.stream()
					.filter(s -> {
						String colorName = (s.getColor() != null) ? s.getColor().getName() : null;
						String composite = (colorName != null && !colorName.isEmpty())
								? colorName + " - " + s.getSize()
								: s.getSize();
						return composite.equals(size) || s.getSize().equals(size);
					})
					.findFirst()
					.orElseThrow(() -> new RuntimeException(
							"Không tìm thấy ProductSize: productId=" + productId + ", size=" + size));

			int current = ps.getQuantity();
			int remain = current - orderQty;

			ps.setQuantity(Math.max(0, remain)); // không để âm

			productSizeDAO.save(ps);

			log.info("Trừ tồn: {} (size {}) | {} → {} (đặt {})",
					productId, size, current, ps.getQuantity(), orderQty);
		}
		log.info("=== HOÀN TẤT TRỪ TỒN KHO ĐƠN #{} ===", order.getId());
	}

	// CỘNG LẠI TỒN KHO THEO SIZE KHI HỦY ĐƠN
	private void addBackStock(Order order) {
		List<OrderDetail> details = orderDetailDAO.findByOrder(order);

		for (OrderDetail detail : details) {
			Product product = detail.getProduct();
			String size = detail.getSize();
			Integer quantity = detail.getQuantity();

			List<ProductSize> sizes = productSizeDAO.findByProductId(Long.valueOf(product.getId()));
			ProductSize ps = sizes.stream()
					.filter(s -> {
						String colorName = (s.getColor() != null) ? s.getColor().getName() : null;
						String composite = (colorName != null && !colorName.isEmpty())
								? colorName + " - " + s.getSize()
								: s.getSize();
						return composite.equals(size) || s.getSize().equals(size);
					})
					.findFirst()
					.orElseThrow(() -> new RuntimeException("Không tìm thấy size " + size + " khi hoàn kho"));

			// Cộng lại tồn kho
			ps.setQuantity(ps.getQuantity() + quantity);
			productSizeDAO.save(ps);
		}
	}
}
