package com.app.service;

import com.app.VNpayConfig;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
@Service
public class VnPayService {

    public String createPaymentUrl(Long orderId, long amountInVnd, String orderInfo, HttpServletRequest request) {
        // VNPAY yêu cầu số tiền * 100
        long vnp_Amount = amountInVnd * 100;
        String vnp_TxnRef = String.valueOf(orderId);
        String vnp_IpAddr = VNpayConfig.getIpAddress(request);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        String vnp_CreateDate = sdf.format(new Date());

        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", VNpayConfig.VNP_VERSION);
        vnp_Params.put("vnp_Command", VNpayConfig.VNP_COMMAND);
        vnp_Params.put("vnp_TmnCode", VNpayConfig.VNP_TMNCODE);
        vnp_Params.put("vnp_Amount", String.valueOf(vnp_Amount));
        vnp_Params.put("vnp_CurrCode", VNpayConfig.VNP_CURRCODE);
        vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
        vnp_Params.put("vnp_OrderInfo", orderInfo);
        vnp_Params.put("vnp_OrderType", "other");
        vnp_Params.put("vnp_Locale", VNpayConfig.VNP_LOCALE);
        vnp_Params.put("vnp_ReturnUrl", VNpayConfig.VNP_RETURNURL);
        vnp_Params.put("vnp_IpAddr", vnp_IpAddr);
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 15);

        String vnp_ExpireDate = new SimpleDateFormat("yyyyMMddHHmmss")
                .format(calendar.getTime());

        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        // Sắp xếp và tạo Query String + Hash Data
        List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();

        for (int i = 0; i < fieldNames.size(); i++) {
            String fieldName = fieldNames.get(i);
            String fieldValue = vnp_Params.get(fieldName);

            if ((fieldValue != null) && (fieldValue.length() > 0)) {
                // Build Hash Data
                hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                // Build Query
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII)).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));

                if (i < fieldNames.size() - 1) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }

        String queryUrl = query.toString();
        String vnp_SecureHash = VNpayConfig.hmacSHA512(VNpayConfig.VNP_HASHSECRET, hashData.toString());
        return VNpayConfig.VNP_URL + "?" + queryUrl + "&vnp_SecureHash=" + vnp_SecureHash;
    }
}