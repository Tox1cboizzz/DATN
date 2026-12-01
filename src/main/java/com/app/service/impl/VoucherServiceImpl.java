package com.app.service.impl;

import com.app.dao.AccountDAO;
import com.app.dao.UserVoucherDAO;
import com.app.dao.VoucherDAO;
import com.app.dto.VoucherValidationResult;
import com.app.entity.UserVoucher;
import com.app.entity.Voucher;
import com.app.service.VoucherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
public class VoucherServiceImpl implements VoucherService {

    @Autowired
    VoucherDAO voucherDAO;

    @Autowired(required = false)
    UserVoucherDAO userVoucherDAO;

    @Autowired
    AccountDAO accountDAO;

    private boolean isVipUser(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        com.app.entity.Account acc = accountDAO.findByUsername(username);
        return acc != null && Boolean.TRUE.equals(acc.getVip());
    }

    @Override
    public List<Voucher> findAll() {
        // Kiểm tra và tự động vô hiệu hóa voucher hết hạn trước
        checkAndExpireVouchers();

        // Trả về tất cả voucher kể cả đã xóa mềm (dành cho admin quản lý)
        return voucherDAO.findAllIncludingDeleted();
    }

    @Override
    public Optional<Voucher> findById(Integer id) {
        return voucherDAO.findById(id);
    }

    @Override
    public Voucher create(Voucher voucher) {
        // Kiểm tra mã voucher không trùng
        if (voucherDAO.existsByCode(voucher.getCode())) {
            throw new IllegalArgumentException("Mã voucher đã tồn tại");
        }

        // Đặt giá trị mặc định
        if (voucher.getUsedCount() == null) {
            voucher.setUsedCount(0);
        }
        if (voucher.getStatus() == null) {
            voucher.setStatus(true);
        }

        return voucherDAO.save(voucher);
    }

    @Override
    public Voucher update(Voucher voucher) {
        // Kiểm tra voucher có tồn tại không
        Optional<Voucher> existing = voucherDAO.findById(voucher.getId());
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy voucher");
        }

        // Kiểm tra mã voucher không trùng nếu đang thay đổi mã
        Voucher existingVoucher = existing.get();
        if (!existingVoucher.getCode().equals(voucher.getCode())) {
            if (voucherDAO.existsByCode(voucher.getCode())) {
                throw new IllegalArgumentException("Mã voucher đã tồn tại");
            }
        }

        return voucherDAO.save(voucher);
    }

    @Override
    public void delete(Integer id) {
        // Chỉ xóa mềm
        if (!voucherDAO.existsById(id)) {
            throw new IllegalArgumentException("Không tìm thấy voucher");
        }
        voucherDAO.deleteById(id);
    }

    @Override
    @Transactional
    public void softDelete(Integer id) {
        Optional<Voucher> voucherOpt = voucherDAO.findById(id);
        if (voucherOpt.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy voucher");
        }

        Voucher voucher = voucherOpt.get();
        voucher.setStatus(false); // Đặt status = false (xóa mềm)
        voucherDAO.save(voucher);
    }

    @Override
    @Transactional
    public void restore(Integer id) {
        Optional<Voucher> voucherOpt = voucherDAO.findById(id);
        if (voucherOpt.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy voucher");
        }

        Voucher voucher = voucherOpt.get();

        // Kiểm tra ngày hết hạn trước khi khôi phục
        if (voucher.getEndDate() != null) {
            Date today = new Date();
            // Normalize dates để so sánh chỉ ngày, không tính giờ
            Date normalizedToday = normalizeDate(today);
            Date normalizedEndDate = normalizeDate(voucher.getEndDate());

            if (normalizedEndDate.before(normalizedToday)) {
                throw new IllegalArgumentException("Không thể khôi phục voucher đã hết hạn (hết hạn ngày " +
                        new java.text.SimpleDateFormat("dd/MM/yyyy").format(voucher.getEndDate()) + ")");
            }
        }

        voucher.setStatus(true); // Khôi phục status về active
        voucherDAO.save(voucher);
    }

    @Override
    public Optional<Voucher> findByCode(String code) {
        return voucherDAO.findByCode(code);
    }

    @Override
    public VoucherValidationResult validateVoucher(String code, Double orderAmount) {
        return validateInternal(code, orderAmount, null);
    }

    private VoucherValidationResult validateInternal(String code, Double orderAmount, String username) {
        // Làm sạch dữ liệu đầu vào
        if (code == null || code.trim().isEmpty()) {
            return VoucherValidationResult.failure("Mã voucher không được để trống");
        }

        code = code.trim().toUpperCase();

        // Tìm voucher
        Optional<Voucher> voucherOpt = voucherDAO.findByCode(code);
        if (voucherOpt.isEmpty()) {
            return VoucherValidationResult.failure("Mã voucher không tồn tại");
        }

        Voucher voucher = voucherOpt.get();

        // Kiểm tra voucher có đang hoạt động không
        if (voucher.getStatus() == null || !voucher.getStatus()) {
            return VoucherValidationResult.failure("Mã voucher đã bị vô hiệu hóa");
        }

        // Voucher dành riêng cho khách hàng VIP
        if (Boolean.TRUE.equals(voucher.getVipOnly()) && !isVipUser(username)) {
            return VoucherValidationResult.failure("Voucher này chỉ dành cho khách hàng VIP");
        }

        // Kiểm tra thời gian hiệu lực
        // Normalize currentDate về đầu ngày để so sánh với DATE type (chỉ có ngày, không có giờ)
        Date currentDate = new Date();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(currentDate);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        Date currentDateNormalized = cal.getTime();

        if (voucher.getStartDate() != null) {
            cal.setTime(voucher.getStartDate());
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
            cal.set(java.util.Calendar.MINUTE, 0);
            cal.set(java.util.Calendar.SECOND, 0);
            cal.set(java.util.Calendar.MILLISECOND, 0);
            Date startDateNormalized = cal.getTime();

            if (currentDateNormalized.before(startDateNormalized)) {
                return VoucherValidationResult.failure("Mã voucher chưa có hiệu lực");
            }
        }

        if (voucher.getEndDate() != null) {
            cal.setTime(voucher.getEndDate());
            cal.set(java.util.Calendar.HOUR_OF_DAY, 23);
            cal.set(java.util.Calendar.MINUTE, 59);
            cal.set(java.util.Calendar.SECOND, 59);
            cal.set(java.util.Calendar.MILLISECOND, 999);
            Date endDateNormalized = cal.getTime();

            if (currentDateNormalized.after(endDateNormalized)) {
                return VoucherValidationResult.failure("Mã voucher đã hết hạn");
            }
        }

        // Kiểm tra giới hạn lượt sử dụng
        if (voucher.getUsageLimit() != null) {
            int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
            if (usedCount >= voucher.getUsageLimit()) {
                return VoucherValidationResult.failure("Mã voucher đã hết lượt sử dụng");
            }
        }

        // Kiểm tra giá trị đơn hàng tối thiểu
        if (voucher.getMinPurchase() != null && orderAmount != null) {
            if (orderAmount < voucher.getMinPurchase()) {
                return VoucherValidationResult.failure(
                        String.format("Đơn hàng phải có giá trị tối thiểu %.0f VNĐ", voucher.getMinPurchase()));
            }
        }

        // Tính toán số tiền giảm
        Double discountAmount = calculateDiscount(code, orderAmount);

        return VoucherValidationResult.success(discountAmount, voucher.getDiscountType());
    }

    @Override
    public VoucherValidationResult validateVoucher(String code, Double orderAmount, String username) {
        // Validate cơ bản trước
        VoucherValidationResult basicValidation = validateInternal(code, orderAmount, username);
        if (!basicValidation.isValid()) {
            return basicValidation;
        }

        // Nếu có username, kiểm tra xem user đã dùng voucher này bao nhiêu lần
        // Kiểm tra maxUsagePerUser
        if (username != null && !username.trim().isEmpty() && userVoucherDAO != null) {
            Optional<Voucher> voucherOpt = voucherDAO.findByCode(code);
            if (voucherOpt.isPresent()) {
                Voucher voucher = voucherOpt.get();

                // LƯU Ý: Logic này đọc maxUsagePerUser từ voucher hiện tại (sau khi admin có thể đã sửa)
                // Nếu admin tăng maxUsagePerUser từ 2 lên 5, user đã dùng 2 lần sẽ có thể dùng thêm 3 lần nữa
                // Điều này hợp lý: admin có thể mở rộng giới hạn để user dùng tiếp
                Integer maxUsagePerUser = voucher.getMaxUsagePerUser();
                if (maxUsagePerUser == null) {
                    // null = mặc định 1 lần (logic cũ)
                    maxUsagePerUser = 1;
                }

                // Lấy thông tin user đã dùng voucher này bao nhiêu lần
                Optional<UserVoucher> userVoucherOpt = userVoucherDAO.findByAccountUsernameAndVoucherId(username, voucher.getId());
                int currentUsageCount = 0;
                if (userVoucherOpt.isPresent()) {
                    UserVoucher userVoucher = userVoucherOpt.get();
                    currentUsageCount = userVoucher.getUsageCount() != null ? userVoucher.getUsageCount() : 0;
                    // Nếu isUsed = true nhưng usageCount = 0, thì coi như đã dùng 1 lần (tương thích với dữ liệu cũ)
                    if (userVoucher.getIsUsed() != null && userVoucher.getIsUsed() && currentUsageCount == 0) {
                        currentUsageCount = 1;
                    }
                }

                // Kiểm tra xem user đã đạt giới hạn chưa (so sánh với maxUsagePerUser hiện tại)
                // Nếu admin tăng maxUsagePerUser, user có thể dùng tiếp nếu currentUsageCount < newMaxUsagePerUser
                if (currentUsageCount >= maxUsagePerUser) {
                    if (maxUsagePerUser == 1) {
                        return VoucherValidationResult.failure("Bạn đã sử dụng voucher này rồi");
                    } else {
                        return VoucherValidationResult.failure("Bạn đã sử dụng voucher này " + currentUsageCount + "/" + maxUsagePerUser + " lần");
                    }
                }
            }
        }

        // Tính toán số tiền giảm
        Double discountAmount = calculateDiscount(code, orderAmount);
        Optional<Voucher> voucherOpt = voucherDAO.findByCode(code);
        if (voucherOpt.isPresent()) {
            return VoucherValidationResult.success(discountAmount, voucherOpt.get().getDiscountType());
        }
        return basicValidation;
    }

    @Override
    public Double calculateDiscount(String code, Double orderAmount) {
        Optional<Voucher> voucherOpt = voucherDAO.findByCode(code);
        if (voucherOpt.isEmpty() || orderAmount == null || orderAmount <= 0) {
            return 0.0;
        }

        Voucher voucher = voucherOpt.get();
        Double discount = 0.0;

        if ("PERCENTAGE".equalsIgnoreCase(voucher.getDiscountType())) {
            // Giảm giá theo phần trăm
            discount = orderAmount * voucher.getDiscountValue() / 100;

            // Áp dụng mức giảm tối đa nếu có
            if (voucher.getMaxDiscount() != null && discount > voucher.getMaxDiscount()) {
                discount = voucher.getMaxDiscount();
            }
        } else if ("FIXED_AMOUNT".equalsIgnoreCase(voucher.getDiscountType())) {
            // Giảm giá số tiền cố định
            discount = voucher.getDiscountValue();

            // Không được vượt quá giá trị đơn hàng
            if (discount > orderAmount) {
                discount = orderAmount;
            }
        }

        return discount;
    }

    @Override
    @Transactional
    public void incrementUsageCount(Integer voucherId) {
        // Sử dụng khóa bi quan để tránh xung đột khi nhiều người dùng cùng lúc
        // Khóa dòng dữ liệu khi đọc để đảm bảo không có transaction khác có thể cập nhật cùng lúc
        Optional<Voucher> voucherOpt = voucherDAO.findById(voucherId);
        if (voucherOpt.isPresent()) {
            Voucher voucher = voucherOpt.get();
            int currentCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;

            // Kiểm tra lại giới hạn lượt sử dụng trước khi tăng
            // Với @Transactional và khóa bi quan, xung đột đồng thời được giảm thiểu
            if (voucher.getUsageLimit() != null) {
                if (currentCount >= voucher.getUsageLimit()) {
                    // Đã hết lượt - không tăng nữa
                    System.out.println("CẢNH BÁO: Voucher ID " + voucherId + " đã hết lượt sử dụng (đã dùng: " + currentCount + ", giới hạn: " + voucher.getUsageLimit() + ")");
                    return;
                }
            }

            // Tăng số lượt đã sử dụng
            voucher.setUsedCount(currentCount + 1);
            voucherDAO.save(voucher);
        }
    }

    @Override
    public List<Voucher> findActiveVouchersFor(String username) {
        boolean vip = isVipUser(username);
        return findActiveVouchers().stream()
                .filter(v -> vip || !Boolean.TRUE.equals(v.getVipOnly()))
                .toList();
    }

    @Override
    public List<Voucher> findActiveVouchers() {
        // Kiểm tra và tự động vô hiệu hóa voucher hết hạn trước
        checkAndExpireVouchers();

        // Normalize currentDate về đầu ngày để so sánh với DATE type
        Date currentDate = new Date();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(currentDate);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        Date currentDateNormalized = cal.getTime();

        // Chỉ trả về voucher đang hoạt động và trong thời gian hiệu lực
        return voucherDAO.findAllActive().stream()
                .filter(v -> {
                    // Kiểm tra endDate
                    if (v.getEndDate() != null) {
                        cal.setTime(v.getEndDate());
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 23);
                        cal.set(java.util.Calendar.MINUTE, 59);
                        cal.set(java.util.Calendar.SECOND, 59);
                        cal.set(java.util.Calendar.MILLISECOND, 999);
                        Date endDateNormalized = cal.getTime();
                        if (currentDateNormalized.after(endDateNormalized)) {
                            return false;
                        }
                    }
                    // Kiểm tra startDate
                    if (v.getStartDate() != null) {
                        cal.setTime(v.getStartDate());
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
                        cal.set(java.util.Calendar.MINUTE, 0);
                        cal.set(java.util.Calendar.SECOND, 0);
                        cal.set(java.util.Calendar.MILLISECOND, 0);
                        Date startDateNormalized = cal.getTime();
                        if (currentDateNormalized.before(startDateNormalized)) {
                            return false;
                        }
                    }
                    return true;
                })
                .toList();
    }

    @Override
    @Transactional
    public void checkAndExpireVouchers() {
        // Normalize currentDate về đầu ngày để so sánh với DATE type
        Date currentDate = new Date();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(currentDate);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        Date currentDateNormalized = cal.getTime();

        // Lấy tất cả voucher đang hoạt động
        List<Voucher> activeVouchers = voucherDAO.findAllActive();

        // Kiểm tra và vô hiệu hóa các voucher đã hết hạn
        for (Voucher voucher : activeVouchers) {
            if (voucher.getEndDate() != null) {
                cal.setTime(voucher.getEndDate());
                cal.set(java.util.Calendar.HOUR_OF_DAY, 23);
                cal.set(java.util.Calendar.MINUTE, 59);
                cal.set(java.util.Calendar.SECOND, 59);
                cal.set(java.util.Calendar.MILLISECOND, 999);
                Date endDateNormalized = cal.getTime();

                if (currentDateNormalized.after(endDateNormalized)) {
                    // Voucher đã hết hạn, tự động chuyển sang không hoạt động
                    voucher.setStatus(false);
                    voucherDAO.save(voucher);
                }
            }
        }
    }

    /**
     * Helper method để normalize date về đầu ngày (00:00:00)
     * Dùng để so sánh chỉ ngày, không tính giờ phút giây
     */
    private Date normalizeDate(Date date) {
        if (date == null) return null;

        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(date);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}

