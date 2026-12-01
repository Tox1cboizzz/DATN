package com.app.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.app.dao.AccountDAO;
import com.app.dao.FeedbackDAO;
import com.app.entity.Account;
import com.app.dto.BestSellerDTO;
import com.app.dto.TopRatedDTO;
import com.app.entity.Category;
import com.app.entity.Voucher;
import com.app.service.CategoryService;
import com.app.service.VoucherService;
import com.app.service.UserVoucherService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.app.dao.ProductDAO;
import com.app.entity.Product;
import com.app.service.ProductService;

import javax.swing.*;

@Controller
public class HomeController {

    @Autowired
    private FeedbackDAO feedbackDAO;

    @Autowired
    private AccountDAO accountDAO;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductDAO productDAO;

    @Autowired
    private VoucherService voucherService;

    @Autowired
    private UserVoucherService userVoucherService;

    @RequestMapping("/")
    public String index(Model model, HttpSession session) {
        List<Product> newArrivals = productService.findNewArrivals();
        List<BestSellerDTO> bestSellers = productService.findBestSellingProductsWithStats();
        List<TopRatedDTO> topRated = productService.findTopRatedProducts(8);
        List<Category> categories = categoryService.findAll();
        Map<Integer, Long> soldCountMap = productDAO.countSoldByProduct().stream()
                .collect(Collectors.toMap(row -> (Integer) row[0], row -> (Long) row[1]));

        Map<Integer, Long> reviewCountMap = feedbackDAO.countReviewsByProduct().stream()
                .collect(Collectors.toMap(row -> (Integer) row[0], row -> (Long) row[1]));

        // Trạng thái VIP cho khối "Đăng ký khách hàng VIP"
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUser = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName() : null;
        Account currentAccount = currentUser != null ? accountDAO.findByUsername(currentUser) : null;
        model.addAttribute("vipLoggedIn", currentAccount != null);
        model.addAttribute("vipActive", currentAccount != null && Boolean.TRUE.equals(currentAccount.getVip()));
        model.addAttribute("vipEmail", currentAccount != null ? currentAccount.getEmail() : null);

        model.addAttribute("newArrivals", newArrivals);
        model.addAttribute("bestSellers", bestSellers);
        model.addAttribute("topRated", topRated);
        model.addAttribute("categories", categories);
        model.addAttribute("soldCountMap", soldCountMap);
        model.addAttribute("reviewCountMap", reviewCountMap);

        return "layout/index";
    }

    @RequestMapping("/about")
    public String about() {
        return "layout/about";
    }

    @RequestMapping("/contact")
    public String contact() {
        return "layout/contact";
    }

    @RequestMapping("/product")
    public String product() {
        return "layout/product";
    }

    @RequestMapping("/admin")
    public String admin() {
        return "redirect:/admin/index.html";
    }

    @GetMapping("/my-profile")
    public String getProfile() {
        return "login/user";
    }

    @GetMapping("/info")
    public String getInfo() {
        return "layout/info";
    }

    @GetMapping("/vouchers")
    public String getVouchers(Model model) {
        // Get current user
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName()
                : null;

        // Get all active vouchers (for "Tất cả" tab)
        List<Voucher> allVouchers = voucherService.findActiveVouchersFor(username);

        // Get saved vouchers for user (for "Voucher của tôi" tab)
        List<Voucher> savedVouchers = username != null
                ? userVoucherService.getSavedVouchers(username)
                : List.of();

        // Get available vouchers (not saved by user) - for "Tất cả" tab
        List<Voucher> availableVouchers = username != null
                ? userVoucherService.getAvailableVouchersForUser(username)
                : allVouchers;

        // Get UserVoucher map để hiển thị số lượt còn lại cho user
        Map<Integer, com.app.entity.UserVoucher> userVoucherMap = new HashMap<>();
        if (username != null) {
            List<com.app.entity.UserVoucher> userVouchers = userVoucherService.getUserVouchersByUsername(username);
            for (com.app.entity.UserVoucher uv : userVouchers) {
                if (uv.getVoucher() != null) {
                    userVoucherMap.put(uv.getVoucher().getId(), uv);
                }
            }
        }

        model.addAttribute("allVouchers", availableVouchers);
        model.addAttribute("savedVouchers", savedVouchers);
        model.addAttribute("userVoucherMap", userVoucherMap);
        model.addAttribute("username", username);
        model.addAttribute("isAuthenticated", username != null);

        return "layout/vouchers";
    }
}