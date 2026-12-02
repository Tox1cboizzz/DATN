package com.app.controller;

import com.app.dao.ProductDAO;
import com.app.entity.Product;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ProductDAO productRepository; // Repository của bạn

    @Value("${gemini.api.key}") // Lưu key trong application.properties
    private String geminiApiKey;

    @PostMapping("/send")
    public ResponseEntity<?> chatWithAI(@RequestBody Map<String, String> payload) {
        String userQuestion = payload.get("message");
        List<Product> products = productRepository.findAll();

        StringBuilder productInfo = new StringBuilder();
        for (Product p : products) {
            String colorName = p.getColor() != null ? p.getColor().getName() : "Mặc định";
            String imagePath = (p.getImage() != null && !p.getImage().isEmpty())
                    ? "/images/" + p.getImage()
                    : "/images/no-image.png";

            // Dữ liệu cung cấp cho AI
            productInfo.append(String.format(
                    "- ID: %d | Tên: %s | Giá: %.0f | Màu: %s | Ảnh: %s\n",
                    p.getId(), p.getName(), p.getPrice(), colorName, imagePath
            ));
        }

        // --- CẤU HÌNH PROMPT ---
        String prompt = String.format("""
            Bạn là nhân viên bán hàng. Dưới đây là danh sách sản phẩm:
            %s
            
            YÊU CẦU TRẢ LỜI:
            Nếu khách hỏi sản phẩm, hãy trả về danh sách theo đúng định dạng Markdown sau (copy y nguyên cấu trúc):
            
            [![Tên sản phẩm](Link_Ảnh)](/product/ID_Sản_Phẩm)
            [**Tên sản phẩm**](/product/ID_Sản_Phẩm)
            Giá: 100.000 VNĐ
            LƯU Ý QUAN TRỌNG:
            1. Thay `ID_Sản_Phẩm` bằng ID số tương ứng trong dữ liệu.
            2. Thay `Link_Ảnh` bằng đường dẫn ảnh trong dữ liệu.
            3. Cú pháp `[![alt](img)](link)` giúp ảnh có thể click được.
            
            Câu hỏi: %s
            """, productInfo, userQuestion);

        String aiResponse = callGeminiAPI(prompt);
        return ResponseEntity.ok(Collections.singletonMap("reply", aiResponse));
    }

    private String callGeminiAPI(String prompt) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=" + geminiApiKey;

        JSONObject jsonBody = new JSONObject();
        JSONArray parts = new JSONArray();
        parts.put(new JSONObject().put("text", prompt));
        jsonBody.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));

        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> request = new HttpEntity<>(jsonBody.toString(), headers);

        try {
            String response = restTemplate.postForObject(url, request, String.class);
            // Parse JSON để lấy text trả lời
            return parseGeminiResponse(response);
        } catch (Exception e) {
            return "Xin lỗi, hệ thống đang bận.";
        }
    }

    // Hàm phụ trợ để parse JSON từ Google trả về
    private String parseGeminiResponse(String jsonResponse) {
        JSONObject json = new JSONObject(jsonResponse);
        return json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text");
    }
}