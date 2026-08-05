package com.app.controller;

import com.app.VNpayConfig;
import com.app.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;



//Ngân hàng	NCB
//Số thẻ	9704198526191432198
//Tên chủ thẻ	NGUYEN VAN A
//Ngày phát hành	07/15
//Mật khẩu OTP	123456
@Controller
@RequestMapping("/pay")
public class PayController {

    @Autowired
    private HttpSession session;

    @Autowired
    private OrderService orderService;

    @GetMapping("/vnpay/return")

    public String vnpayReturn(@RequestParam Map<String, String> params,
                              HttpServletRequest request,
                              Model model) {
        System.out.println("===== VNPAY CALLBACK =====");
        System.out.println(params);

        String secureHash = params.get("vnp_SecureHash");

        params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");

        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();

        for (int i = 0; i < fieldNames.size(); i++) {

            String field = fieldNames.get(i);
            String value = params.get(field);

            if (value != null && !value.isEmpty()) {

                hashData.append(field)
                        .append("=")
                        .append(URLEncoder.encode(value, StandardCharsets.US_ASCII));

                if (i < fieldNames.size() - 1) {
                    hashData.append("&");
                }
            }
        }

        String signValue = VNpayConfig.hmacSHA512(
                VNpayConfig.VNP_HASHSECRET,
                hashData.toString());

        if (!signValue.equals(secureHash)) {

            model.addAttribute("message", "Sai chữ ký VNPay!");
            return "cart/view";
        }

        Long orderId = Long.valueOf(params.get("vnp_TxnRef"));
        String responseCode = params.get("vnp_ResponseCode");

        if ("00".equals(responseCode)) {

            // Cập nhật trạng thái đơn
            orderService.updatePaymentStatus(orderId, true);

            // Xóa giỏ hàng sau khi thanh toán thành công
            session.removeAttribute("cart");

            model.addAttribute("message", "Thanh toán VNPAY thành công!");

        } else {

            orderService.updatePaymentStatus(orderId, false);

            model.addAttribute("message",
                    "Thanh toán thất bại! Mã lỗi: " + responseCode);
        }

        return "redirect:/order/detail/" + orderId + "?vnp_ResponseCode=" + responseCode;
    }
}