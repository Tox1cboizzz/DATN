package com.app.controller;

import com.app.dao.FeedbackDAO;
import com.app.dao.OrderDAO;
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
    public ResponseEntity<List<ReviewableProductDTO>> getReviewableProducts(@PathVariable Long orderId) {
        try {
            Order order = orderService.findById(orderId);
            if (order == null || !"Hoàn thành".equals(order.getStatus())) {
                return ResponseEntity.badRequest().body(Collections.emptyList());
            }
            List<ReviewableProductDTO> reviewableProducts = order.getOrderDetails().stream()
                    .map(detail -> new ReviewableProductDTO(
                            detail.getProduct().getId(),
                            detail.getProduct().getName(),
                            detail.getProduct().getImage()
                    ))
                    .collect(Collectors.toList());
            return ResponseEntity.ok(reviewableProducts);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Collections.emptyList());
        }
    }

    // Endpoint để gửi đánh giá
    @PostMapping("/review")
    public ResponseEntity<String> submitReview(@RequestBody ReviewDTO reviewDTO) {
        try {
            FeedBacks review = new FeedBacks();
            review.setProduct(productService.findById(reviewDTO.getProductId()).orElse(null));
            review.setAccount(accountService.findByUsername(reviewDTO.getUsername()));
            review.setStar(reviewDTO.getRating());
            review.setReview(reviewDTO.getComment());
            feedbackDAO.save(review);
            return ResponseEntity.ok("Gửi đánh giá thành công.");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Lỗi khi gửi đánh giá: " + e.getMessage());
        }
    }
}