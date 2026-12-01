package com.app.controller;

import com.app.entity.OrderDetail;
import org.springframework.transaction.annotation.Transactional;
import com.app.dao.FeedbackDAO;
import com.app.dao.OrderDAO;
import com.app.dao.OrderDetailDAO;
import com.app.dto.ReviewDTO;
import com.app.dto.ReviewableProductDTO;
import com.app.entity.FeedBacks;
import com.app.entity.Order;
import com.app.service.AccountService;
import com.app.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.app.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("order")
public class OrderController {

    @Autowired
    OrderDetailDAO orderDetailDAO;

    @Autowired
    OrderService orderService;

    @Autowired
    ProductService productService;

    @Autowired
    OrderDAO orderDAO;

    @Autowired
    FeedbackDAO feedbackDAO;

    @Autowired
    AccountService accountService;


    @RequestMapping("list")
    public String list(Model model, HttpServletRequest request) {
        String username = request.getRemoteUser();

        model.addAttribute("pendingOrders", orderService.findByUsername(username, "Đã đặt"));
        model.addAttribute("confirmedOrders", orderService.findByUsername(username, "Đã xác nhận"));
        model.addAttribute("deliveredOrders", orderService.findByUsername(username, "Đang giao"));
        model.addAttribute("completedOrders", orderService.findByUsername(username, "Hoàn thành"));
        model.addAttribute("cancelOrders", orderService.findByUsername(username, "Đã hủy"));

        return "order/list";
    }

    @RequestMapping("checkout")
    public String checkout() {
        return "order/checkout";
    }

    @RequestMapping("detail/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {

        model.addAttribute("order", orderService.findById(id));
        return "order/detail";
    }

    @PostMapping("/cancel/{id}")
    public String cancelOrder(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Order order = orderService.findById(id);
            if (order == null) {
                redirectAttributes.addFlashAttribute("message", "Đơn hàng không tồn tại.");
                return "redirect:/order/list";
            }

            // Danh sách trạng thái được phép hủy:
            List<String> cancellable = Arrays.asList("Đã đặt", "Đã xác nhận");

            if (!cancellable.contains(order.getStatus())) {
                redirectAttributes.addFlashAttribute(
                        "message",
                        "Không thể hủy đơn hàng ở trạng thái: " + order.getStatus()
                );
                return "redirect:/order/list";
            }

            order.setStatus("Đã hủy");
            orderDAO.save(order);

            redirectAttributes.addFlashAttribute("message", "Hủy đơn hàng thành công.");
            return "redirect:/order/list";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Lỗi khi hủy đơn hàng: " + e.getMessage());
            return "redirect:/order/list";
        }
    }

    // Endpoint để lấy danh sách sản phẩm cần đánh giá
    @GetMapping("/reviews/{orderId}")
    public ResponseEntity<List<ReviewableProductDTO>> getReviewableProducts(
            @PathVariable Long orderId,
            HttpServletRequest request) {

        try {
            Order order = orderService.findById(orderId);

            if (order == null
                    || !"Hoàn thành".equals(order.getStatus())
                    || request.getRemoteUser() == null
                    || !request.getRemoteUser().equals(order.getAccount().getUsername())) {
                return ResponseEntity.badRequest().body(Collections.emptyList());
            }

            List<ReviewableProductDTO> reviewableProducts =
                    order.getOrderDetails().stream()
                            .filter(detail -> !Boolean.TRUE.equals(detail.getReviewstatus()))
                            .map(detail -> new ReviewableProductDTO(
                                    detail.getId(),
                                    detail.getProduct().getId(),
                                    detail.getProduct().getName(),
                                    detail.getProduct().getImage()
                            ))
                            .collect(Collectors.toList());

            return ResponseEntity.ok(reviewableProducts);

        } catch (Exception e) {
            log.error("Lỗi lấy sản phẩm cần đánh giá", e);
            return ResponseEntity.status(500).body(Collections.emptyList());
        }
    }

    // Endpoint để gửi đánh giá
    @PostMapping("/review")
    @Transactional
    public ResponseEntity<String> submitReview(
            @RequestBody ReviewDTO reviewDTO,
            HttpServletRequest request) {

        try {
            if (request.getRemoteUser() == null) {
                return ResponseEntity.status(401).body("Vui lòng đăng nhập!");
            }

            if (reviewDTO.getOrderDetailId() == null) {
                return ResponseEntity.badRequest().body("Thiếu thông tin sản phẩm trong đơn hàng!");
            }

            if (reviewDTO.getRating() == null
                    || reviewDTO.getRating() < 1
                    || reviewDTO.getRating() > 5) {
                return ResponseEntity.badRequest().body("Số sao đánh giá không hợp lệ!");
            }

            OrderDetail detail = orderDetailDAO.findById(reviewDTO.getOrderDetailId())
                    .orElse(null);

            if (detail == null) {
                return ResponseEntity.badRequest().body("Không tìm thấy sản phẩm trong đơn hàng!");
            }

            // Kiểm tra chủ sở hữu đơn hàng
            if (!request.getRemoteUser().equals(detail.getOrder().getAccount().getUsername())) {
                return ResponseEntity.status(403).body("Bạn không có quyền đánh giá đơn hàng này!");
            }

            // Chỉ đánh giá đơn hàng đã hoàn thành
            if (!"Hoàn thành".equals(detail.getOrder().getStatus())) {
                return ResponseEntity.badRequest().body("Đơn hàng chưa hoàn thành!");
            }

            // Chặn đánh giá lần thứ hai
            if (Boolean.TRUE.equals(detail.getReviewstatus())) {
                return ResponseEntity.status(409).body("Sản phẩm này đã được đánh giá rồi!");
            }

            // Kiểm tra productId có đúng với chi tiết đơn hàng
            if (detail.getProduct() == null
                    || !detail.getProduct().getId().equals(reviewDTO.getProductId())) {
                return ResponseEntity.badRequest().body("Sản phẩm không hợp lệ!");
            }

            FeedBacks review = new FeedBacks();
            review.setProduct(detail.getProduct());
            review.setAccount(detail.getOrder().getAccount());
            review.setStar(reviewDTO.getRating());
            review.setReview(reviewDTO.getComment());
            review.setVariant(detail.getSize());

            feedbackDAO.save(review);

            // Đánh dấu đã đánh giá
            detail.setReviewstatus(true);
            orderDetailDAO.save(detail);

            return ResponseEntity.ok("Gửi đánh giá thành công!");

        } catch (Exception e) {
            log.error("Lỗi khi gửi đánh giá", e);
            return ResponseEntity.status(500).body("Lỗi khi gửi đánh giá!");
        }
    }
}