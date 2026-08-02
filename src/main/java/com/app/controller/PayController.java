package com.app.controller;

import com.app.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
@RequestMapping("/pay")
public class PayController {

    @GetMapping("/vnpay/return")
    public String vnpayReturn(@RequestParam Map<String, String> params, Model model) {

        String responseCode = params.get("vnp_ResponseCode");

        String message;
        if ("00".equals(responseCode)) {
            message = "Thanh toán VNPAY thành công!";
        } else {
            message = "Thanh toán VNPAY thất bại (Mã lỗi: " + responseCode + ")";
        }

        model.addAttribute("message", message);
        return "cart/view"; // Trả về view hiển thị
    }
}
