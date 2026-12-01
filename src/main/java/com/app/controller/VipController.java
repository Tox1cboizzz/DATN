package com.app.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.service.VipService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/vip")
public class VipController {

    @Autowired
    private VipService vipService;

    /** Khách đang đăng nhập đăng ký VIP. */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestParam(value = "email", required = false) String email,
            HttpServletRequest request) {
        String username = request.getRemoteUser();
        if (username == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Vui lòng đăng nhập để đăng ký VIP"));
        }
        try {
            String sentTo = vipService.register(username, email);
            return ResponseEntity.ok(Map.of("success", true,
                    "message", "Đăng ký VIP thành công! Chúng tôi đã gửi mail xác nhận tới " + sentTo));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Có lỗi xảy ra, vui lòng thử lại"));
        }
    }

    /** Admin/nhân viên: gửi mail thông báo voucher VIP cho toàn bộ khách VIP. */
    @PostMapping("/notify/{voucherId}")
    public ResponseEntity<Map<String, Object>> notifyVoucher(@PathVariable Integer voucherId) {
        try {
            int count = vipService.notifyVipVoucher(voucherId);
            return ResponseEntity.ok(Map.of("success", true, "count", count,
                    "message", count == 0 ? "Chưa có khách VIP nào có email để gửi"
                            : "Đã gửi thông báo tới " + count + " khách VIP"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
