package com.app.rest.controller;

import com.app.dto.VoucherValidationResult;
import com.app.entity.Voucher;
import com.app.service.UserVoucherService;
import com.app.service.VoucherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/vouchers")
@Validated
public class VoucherRestController {

    @Autowired
    VoucherService voucherService;

    @Autowired
    UserVoucherService userVoucherService;

    /**
     * Lấy tất cả voucher (dành cho Admin)
     */
    @GetMapping
    public ResponseEntity<List<Voucher>> getAllVouchers() {
        List<Voucher> vouchers = voucherService.findAll();
        return ResponseEntity.ok(vouchers);
    }

    /**
     * Lấy danh sách voucher đang hoạt động
     */
    @GetMapping("/active")
    public ResponseEntity<List<Voucher>> getActiveVouchers() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName() : null;
        List<Voucher> vouchers = voucherService.findActiveVouchersFor(username);
        return ResponseEntity.ok(vouchers);
    }

    /**
     * Lấy voucher theo ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getVoucherById(@PathVariable Integer id) {
        Optional<Voucher> voucher = voucherService.findById(id);
        if (voucher.isPresent()) {
            return ResponseEntity.ok(voucher.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(createErrorResponse("Voucher không tồn tại"));
    }

    /**
     * Tạo voucher mới (chỉ Admin)
     * Có kiểm tra và làm sạch dữ liệu đầu vào để chống tấn công
     */
    @PostMapping
    public ResponseEntity<?> createVoucher(@Valid @RequestBody Voucher voucher) {
        try {
            // Làm sạch mã voucher: loại bỏ ký tự đặc biệt, chuyển thành chữ hoa
            if (voucher.getCode() != null) {
                voucher.setCode(voucher.getCode().trim().toUpperCase().replaceAll("[^A-Z0-9_-]", ""));
            }

            // Kiểm tra loại giảm giá
            if (voucher.getDiscountType() != null) {
                String discountType = voucher.getDiscountType().toUpperCase();
                if (!discountType.equals("PERCENTAGE") && !discountType.equals("FIXED_AMOUNT")) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(createErrorResponse("Loại giảm giá phải là PERCENTAGE hoặc FIXED_AMOUNT"));
                }
                voucher.setDiscountType(discountType);
            }

            // Kiểm tra phần trăm giảm giá
            if ("PERCENTAGE".equals(voucher.getDiscountType()) && voucher.getDiscountValue() != null) {
                if (voucher.getDiscountValue() < 0 || voucher.getDiscountValue() > 100) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(createErrorResponse("Phần trăm giảm giá phải từ 0 đến 100"));
                }
            }

            Voucher created = voucherService.create(voucher);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi tạo voucher: " + e.getMessage()));
        }
    }

    /**
     * Cập nhật voucher (chỉ Admin)
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateVoucher(@PathVariable Integer id, @Valid @RequestBody Voucher voucher) {
        try {
            // Kiểm tra voucher có tồn tại không
            Optional<Voucher> existing = voucherService.findById(id);
            if (existing.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Voucher không tồn tại"));
            }

            // Làm sạch mã voucher
            if (voucher.getCode() != null) {
                voucher.setCode(voucher.getCode().trim().toUpperCase().replaceAll("[^A-Z0-9_-]", ""));
            }

            // Kiểm tra loại giảm giá
            if (voucher.getDiscountType() != null) {
                String discountType = voucher.getDiscountType().toUpperCase();
                if (!discountType.equals("PERCENTAGE") && !discountType.equals("FIXED_AMOUNT")) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(createErrorResponse("Loại giảm giá phải là PERCENTAGE hoặc FIXED_AMOUNT"));
                }
                voucher.setDiscountType(discountType);
            }

            voucher.setId(id);
            Voucher updated = voucherService.update(voucher);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi cập nhật voucher: " + e.getMessage()));
        }
    }

    /**
     * Xóa mềm voucher (chỉ Admin)
     * Không xóa khỏi database mà chỉ đặt status = false
     * Giữ lại lịch sử đơn hàng và tránh lỗi ràng buộc khóa ngoại
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteVoucher(@PathVariable Integer id) {
        try {
            voucherService.softDelete(id); // Dùng xóa mềm thay vì xóa cứng
            return ResponseEntity.ok(createSuccessResponse("Đã vô hiệu hóa voucher thành công"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi xóa voucher: " + e.getMessage()));
        }
    }

    /**
     * Khôi phục voucher đã xóa (chỉ Admin)
     */
    @PostMapping("/{id}/restore")
    public ResponseEntity<?> restoreVoucher(@PathVariable Integer id) {
        try {
            voucherService.restore(id);
            return ResponseEntity.ok(createSuccessResponse("Khôi phục voucher thành công"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi khôi phục voucher: " + e.getMessage()));
        }
    }

    /**
     * Kiểm tra voucher có hợp lệ không
     * Kiểm tra: tồn tại, hạn sử dụng, điều kiện đơn hàng, lượt sử dụng còn lại
     */
    @PostMapping("/validate")
    public ResponseEntity<?> validateVoucher(
            @RequestParam @NotBlank(message = "Voucher code is required") String code,
            @RequestParam(required = false) @Positive(message = "Order amount must be positive") Double orderAmount,
            @RequestParam(required = false) String username) {

        try {
            username = resolveUsername(username);
            // Làm sạch mã voucher
            code = code.trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "");

            if (orderAmount == null) {
                orderAmount = 0.0;
            }

            // Validate với username nếu có để kiểm tra user đã dùng chưa
            VoucherValidationResult result;
            if (username != null && !username.trim().isEmpty()) {
                result = voucherService.validateVoucher(code, orderAmount, username);
            } else {
                result = voucherService.validateVoucher(code, orderAmount);
            }

            if (result.isValid()) {
                Map<String, Object> response = new HashMap<>();
                response.put("valid", true);
                response.put("message", result.getMessage());
                response.put("discountAmount", result.getDiscountAmount());
                response.put("discountType", result.getDiscountType());
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(createErrorResponse(result.getMessage()));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi kiểm tra voucher: " + e.getMessage()));
        }
    }

    /**
     * Áp dụng voucher và tính toán giảm giá
     * Trả về số tiền giảm để frontend hiển thị tổng đơn hàng sau giảm
     */
    @PostMapping("/apply")
    public ResponseEntity<?> applyVoucher(
            @RequestParam @NotBlank(message = "Voucher code is required") String code,
            @RequestParam @NotNull(message = "Order amount is required") @Positive(message = "Order amount must be positive") Double orderAmount,
            @RequestParam(required = false) String username) {

        try {
            username = resolveUsername(username);
            // Làm sạch mã voucher
            code = code.trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "");

            // Kiểm tra voucher trước (với username nếu có để kiểm tra user đã dùng chưa)
            VoucherValidationResult validation;
            if (username != null && !username.trim().isEmpty()) {
                validation = voucherService.validateVoucher(code, orderAmount, username);
            } else {
                validation = voucherService.validateVoucher(code, orderAmount);
            }

            if (!validation.isValid()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(createErrorResponse(validation.getMessage()));
            }

            // Tính toán số tiền giảm
            Double discountAmount = voucherService.calculateDiscount(code, orderAmount);
            Double finalAmount = orderAmount - discountAmount;

            // Lấy thông tin voucher
            Optional<Voucher> voucherOpt = voucherService.findByCode(code);
            Voucher voucher = voucherOpt.orElse(null);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("voucherCode", code);
            response.put("originalAmount", orderAmount);
            response.put("discountAmount", discountAmount);
            response.put("discountType", validation.getDiscountType());
            response.put("finalAmount", finalAmount);
            if (voucher != null) {
                response.put("voucherName", voucher.getName());
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi áp dụng voucher: " + e.getMessage()));
        }
    }

    /**
     * Tăng lượt sử dụng voucher sau khi thanh toán thành công
     */
    @PutMapping("/{id}/increment-usage")
    public ResponseEntity<?> incrementUsage(@PathVariable Integer id) {
        try {
            voucherService.incrementUsageCount(id);
            return ResponseEntity.ok(createSuccessResponse("Cập nhật lượt sử dụng thành công"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi cập nhật lượt sử dụng: " + e.getMessage()));
        }
    }

    /**
     * Áp dụng voucher và tự động tăng lượt sử dụng
     * Dùng sau khi thanh toán thành công
     * Lưu ý: Endpoint này hiện không được sử dụng, logic đã được xử lý trong
     * OrderServiceImpl
     */
    @PostMapping("/apply-and-increment")
    public ResponseEntity<?> applyAndIncrement(
            @RequestParam @NotBlank(message = "Voucher code is required") String code,
            @RequestParam @NotNull(message = "Order amount is required") @Positive(message = "Order amount must be positive") Double orderAmount,
            @RequestParam(required = false) String username) {

        try {
            username = resolveUsername(username);
            // Làm sạch mã voucher
            code = code.trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "");

            // Kiểm tra và tính toán giảm giá (với username nếu có để kiểm tra user đã dùng
            // chưa)
            VoucherValidationResult validation;
            if (username != null && !username.trim().isEmpty()) {
                validation = voucherService.validateVoucher(code, orderAmount, username);
            } else {
                validation = voucherService.validateVoucher(code, orderAmount);
            }

            if (!validation.isValid()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(createErrorResponse(validation.getMessage()));
            }

            Double discountAmount = voucherService.calculateDiscount(code, orderAmount);
            Double finalAmount = orderAmount - discountAmount;

            // Lấy voucher và tăng lượt sử dụng
            Optional<Voucher> voucherOpt = voucherService.findByCode(code);
            if (voucherOpt.isPresent()) {
                voucherService.incrementUsageCount(voucherOpt.get().getId());

                // Đánh dấu user đã dùng voucher (nếu có username)
                if (username != null && !username.trim().isEmpty() && userVoucherService != null) {
                    try {
                        userVoucherService.createOrMarkAsUsed(username, voucherOpt.get().getId());
                    } catch (Exception e) {
                        // Log lỗi nhưng không throw
                        System.out.println("WARNING: Không thể đánh dấu voucher đã dùng: " + e.getMessage());
                    }
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("voucherCode", code);
            response.put("originalAmount", orderAmount);
            response.put("discountAmount", discountAmount);
            response.put("finalAmount", finalAmount);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi áp dụng voucher: " + e.getMessage()));
        }
    }

    /**
     * Lưu voucher vào danh sách voucher của người dùng
     */
    @PostMapping("/{id}/save")
    public ResponseEntity<?> saveVoucher(@PathVariable Integer id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName()
                : null;

        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(createErrorResponse("Vui lòng đăng nhập để lưu voucher"));
        }

        try {
            userVoucherService.saveVoucher(username, id);
            return ResponseEntity.ok(createSuccessResponse("Đã lưu voucher thành công"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi lưu voucher: " + e.getMessage()));
        }
    }

    /**
     * Lấy danh sách voucher đã lưu của người dùng
     */
    @GetMapping("/my-vouchers")
    public ResponseEntity<?> getMyVouchers() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName()
                : null;

        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(createErrorResponse("Vui lòng đăng nhập"));
        }

        try {
            List<Voucher> savedVouchers = userVoucherService.getSavedVouchers(username);
            return ResponseEntity.ok(savedVouchers);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi lấy danh sách voucher: " + e.getMessage()));
        }
    }

    /**
     * Kiểm tra voucher đã được người dùng lưu chưa
     */
    @GetMapping("/{id}/is-saved")
    public ResponseEntity<?> isVoucherSaved(@PathVariable Integer id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")
                ? auth.getName()
                : null;

        if (username == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("saved", false);
            return ResponseEntity.ok(response);
        }

        boolean saved = userVoucherService.isVoucherSaved(username, id);
        Map<String, Object> response = new HashMap<>();
        response.put("saved", saved);
        return ResponseEntity.ok(response);
    }

    /**
     * Tự động lấy mã voucher có giảm giá nhiều nhất
     */
    @GetMapping("/best")
    public ResponseEntity<?> getBestVoucher(
            @RequestParam @NotNull(message = "Order amount is required") @Positive(message = "Order amount must be positive") Double orderAmount,
            @RequestParam(required = false) String username) {
        try {
            username = resolveUsername(username);
            List<Voucher> activeVouchers = voucherService.findActiveVouchers();
            Voucher bestVoucher = null;
            double maxDiscount = 0;

            for (Voucher v : activeVouchers) {
                VoucherValidationResult result;
                if (username != null && !username.trim().isEmpty()) {
                    result = voucherService.validateVoucher(v.getCode(), orderAmount, username);
                } else {
                    result = voucherService.validateVoucher(v.getCode(), orderAmount);
                }

                if (result.isValid()) {
                    if (result.getDiscountAmount() > maxDiscount) {
                        maxDiscount = result.getDiscountAmount();
                        bestVoucher = v;
                    }
                }
            }

            if (bestVoucher != null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", bestVoucher.getCode());
                response.put("discountAmount", maxDiscount);
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.ok(createErrorResponse("Không có voucher phù hợp"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Lỗi khi tìm voucher tốt nhất: " + e.getMessage()));
        }
    }

    /**
     * Ưu tiên tài khoản đang đăng nhập (không tin hoàn toàn username do trình duyệt gửi lên),
     * chỉ dùng tham số username khi chưa đăng nhập.
     */
    private String resolveUsername(String requestedUsername) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return requestedUsername;
    }

    // Các phương thức hỗ trợ
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }

    private Map<String, Object> createSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        return response;
    }
}
