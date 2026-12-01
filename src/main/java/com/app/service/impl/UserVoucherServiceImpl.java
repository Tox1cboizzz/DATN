package com.app.service.impl;

import com.app.dao.AccountDAO;
import com.app.dao.UserVoucherDAO;
import com.app.dao.VoucherDAO;
import com.app.entity.Account;
import com.app.entity.UserVoucher;
import com.app.entity.Voucher;
import com.app.service.UserVoucherService;
import com.app.service.VoucherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UserVoucherServiceImpl implements UserVoucherService {

    @Autowired
    UserVoucherDAO userVoucherDAO;

    @Autowired
    AccountDAO accountDAO;

    @Autowired
    VoucherDAO voucherDAO;

    @Autowired
    VoucherService voucherService;

    @Override
    @Transactional
    public UserVoucher saveVoucher(String username, Integer voucherId) {
        // Kiểm tra voucher đã được lưu chưa
        if (userVoucherDAO.existsByAccountUsernameAndVoucherId(username, voucherId)) {
            throw new IllegalArgumentException("Voucher đã được lưu rồi");
        }

        Optional<Account> accountOpt = accountDAO.findById(username);
        if (accountOpt.isEmpty()) {
            throw new IllegalArgumentException("Tài khoản không tồn tại");
        }

        Optional<Voucher> voucherOpt = voucherDAO.findById(voucherId);
        if (voucherOpt.isEmpty()) {
            throw new IllegalArgumentException("Voucher không tồn tại");
        }

        Voucher voucher = voucherOpt.get();

        // Kiểm tra voucher còn hoạt động
        if (voucher.getStatus() == null || !voucher.getStatus()) {
            throw new IllegalArgumentException("Voucher đã bị vô hiệu hóa");
        }

        // Voucher VIP chỉ khách VIP mới được lưu
        if (Boolean.TRUE.equals(voucher.getVipOnly()) && !Boolean.TRUE.equals(accountOpt.get().getVip())) {
            throw new IllegalArgumentException("Voucher này chỉ dành cho khách hàng VIP");
        }

        // Kiểm tra voucher chưa hết hạn
        Date currentDate = new Date();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(currentDate);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        Date currentDateNormalized = cal.getTime();

        if (voucher.getEndDate() != null) {
            cal.setTime(voucher.getEndDate());
            cal.set(java.util.Calendar.HOUR_OF_DAY, 23);
            cal.set(java.util.Calendar.MINUTE, 59);
            cal.set(java.util.Calendar.SECOND, 59);
            cal.set(java.util.Calendar.MILLISECOND, 999);
            Date endDateNormalized = cal.getTime();

            if (currentDateNormalized.after(endDateNormalized)) {
                throw new IllegalArgumentException("Voucher đã hết hạn");
            }
        }

        // Kiểm tra voucher chưa có hiệu lực (nếu có startDate)
        if (voucher.getStartDate() != null) {
            cal.setTime(voucher.getStartDate());
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
            cal.set(java.util.Calendar.MINUTE, 0);
            cal.set(java.util.Calendar.SECOND, 0);
            cal.set(java.util.Calendar.MILLISECOND, 0);
            Date startDateNormalized = cal.getTime();

            if (currentDateNormalized.before(startDateNormalized)) {
                throw new IllegalArgumentException("Voucher chưa có hiệu lực");
            }
        }

        // Kiểm tra voucher còn lượt sử dụng
        if (voucher.getUsageLimit() != null) {
            int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
            if (usedCount >= voucher.getUsageLimit()) {
                throw new IllegalArgumentException("Voucher đã hết lượt sử dụng");
            }
        }

        UserVoucher userVoucher = new UserVoucher();
        userVoucher.setAccount(accountOpt.get());
        userVoucher.setVoucher(voucher);
        userVoucher.setSavedDate(new Date());
        userVoucher.setIsUsed(false);

        return userVoucherDAO.save(userVoucher);
    }

    @Override
    public boolean isVoucherSaved(String username, Integer voucherId) {
        return userVoucherDAO.existsByAccountUsernameAndVoucherId(username, voucherId);
    }

    @Override
    public List<Voucher> getSavedVouchers(String username) {
        // Kiểm tra và tự động vô hiệu hóa voucher hết hạn trước
        voucherService.checkAndExpireVouchers();

        // Normalize currentDate về đầu ngày để so sánh với DATE type
        Date currentDate = new Date();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(currentDate);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        Date currentDateNormalized = cal.getTime();

        List<UserVoucher> userVouchers = userVoucherDAO.findByAccountUsername(username);
        return userVouchers.stream()
                // Lấy voucher đã lưu và chưa đạt giới hạn sử dụng
                // LƯU Ý: Logic này đọc maxUsagePerUser từ voucher hiện tại (sau khi admin có thể đã sửa)
                // Nếu admin tăng maxUsagePerUser, voucher sẽ hiển thị lại cho user đã đạt giới hạn cũ
                .filter(uv -> {
                    Voucher v = uv.getVoucher();
                    Integer maxUsagePerUser = v.getMaxUsagePerUser();
                    if (maxUsagePerUser == null) {
                        maxUsagePerUser = 1; // Mặc định 1 lần
                    }

                    int currentUsage = uv.getUsageCount() != null ? uv.getUsageCount() : 0;
                    // Nếu isUsed = true nhưng usageCount = 0, thì coi như đã dùng 1 lần (tương thích với dữ liệu cũ)
                    if (uv.getIsUsed() != null && uv.getIsUsed() && currentUsage == 0) {
                        currentUsage = 1;
                    }

                    // Chỉ hiển thị nếu chưa đạt giới hạn (so sánh với maxUsagePerUser hiện tại)
                    // Nếu admin tăng maxUsagePerUser, voucher sẽ hiển thị lại
                    return currentUsage < maxUsagePerUser;
                })
                .map(UserVoucher::getVoucher)
                // Chỉ lấy voucher còn hoạt động và trong thời gian hiệu lực
                .filter(v -> v.getStatus() != null && v.getStatus())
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
                .collect(Collectors.toList());
    }

    @Override
    public List<Voucher> getAvailableVouchersForUser(String username) {
        // Kiểm tra và tự động vô hiệu hóa voucher hết hạn trước
        voucherService.checkAndExpireVouchers();

        // Sử dụng findActiveVouchers để lấy voucher còn hoạt động và chưa hết hạn
        List<Voucher> allActiveVouchers = voucherService.findActiveVouchersFor(username);

        // Lấy danh sách UserVoucher của người dùng này
        List<UserVoucher> userVouchers = userVoucherDAO.findByAccountUsername(username);

        // Lấy danh sách ID voucher đã lưu (chưa dùng) - sẽ hiển thị trong tab "Voucher của tôi"
        List<Integer> savedVoucherIds = userVouchers.stream()
                .filter(uv -> uv.getIsUsed() == null || !uv.getIsUsed())
                .map(uv -> uv.getVoucher().getId())
                .collect(Collectors.toList());

        // Lấy danh sách ID voucher đã đạt giới hạn sử dụng - không hiển thị trong "Tất cả"
        // LƯU Ý: Logic này đọc maxUsagePerUser từ voucher hiện tại (sau khi admin có thể đã sửa)
        // Nếu admin tăng maxUsagePerUser, voucher sẽ hiển thị lại trong "Tất cả" cho user đã đạt giới hạn cũ
        List<Integer> usedVoucherIds = userVouchers.stream()
                .filter(uv -> {
                    Voucher v = uv.getVoucher();
                    Integer maxUsagePerUser = v.getMaxUsagePerUser();
                    if (maxUsagePerUser == null) {
                        maxUsagePerUser = 1; // Mặc định 1 lần
                    }

                    int currentUsage = uv.getUsageCount() != null ? uv.getUsageCount() : 0;
                    // Nếu isUsed = true nhưng usageCount = 0, thì coi như đã dùng 1 lần (tương thích với dữ liệu cũ)
                    if (uv.getIsUsed() != null && uv.getIsUsed() && currentUsage == 0) {
                        currentUsage = 1;
                    }

                    // Nếu đã đạt giới hạn (so sánh với maxUsagePerUser hiện tại), thì không hiển thị trong "Tất cả"
                    // Nếu admin tăng maxUsagePerUser, voucher sẽ không bị loại bỏ nữa
                    return currentUsage >= maxUsagePerUser;
                })
                .map(uv -> uv.getVoucher().getId())
                .collect(Collectors.toList());

        // Lọc ra các voucher:
        // 1. Chưa được lưu (sẽ hiển thị trong tab "Tất cả")
        // 2. Chưa được dùng (isUsed = false hoặc null)
        return allActiveVouchers.stream()
                .filter(v -> !savedVoucherIds.contains(v.getId())) // Chưa lưu
                .filter(v -> !usedVoucherIds.contains(v.getId())) // Chưa dùng
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void markVoucherAsUsed(String username, Integer voucherId) {
        Optional<UserVoucher> userVoucherOpt = userVoucherDAO.findByAccountUsernameAndVoucherId(username, voucherId);
        if (userVoucherOpt.isPresent()) {
            UserVoucher userVoucher = userVoucherOpt.get();
            userVoucher.setIsUsed(true);
            userVoucher.setUsedDate(new Date());
            userVoucherDAO.save(userVoucher);
        }
    }

    @Override
    @Transactional
    public UserVoucher createOrMarkAsUsed(String username, Integer voucherId) {
        // Kiểm tra xem user đã có record UserVoucher chưa
        Optional<UserVoucher> userVoucherOpt = userVoucherDAO.findByAccountUsernameAndVoucherId(username, voucherId);

        if (userVoucherOpt.isPresent()) {
            // Đã có record, tăng usageCount
            UserVoucher userVoucher = userVoucherOpt.get();
            int currentCount = userVoucher.getUsageCount() != null ? userVoucher.getUsageCount() : 0;
            // Nếu isUsed = true nhưng usageCount = 0, thì coi như đã dùng 1 lần (backward compatibility)
            if (userVoucher.getIsUsed() != null && userVoucher.getIsUsed() && currentCount == 0) {
                currentCount = 1;
            }
            userVoucher.setUsageCount(currentCount + 1);
            userVoucher.setIsUsed(true);
            userVoucher.setUsedDate(new Date());
            return userVoucherDAO.save(userVoucher);
        } else {
            // Chưa có record, tạo mới với usageCount = 1 (user dùng voucher mà không lưu trước)
            Optional<Account> accountOpt = accountDAO.findById(username);
            if (accountOpt.isEmpty()) {
                throw new IllegalArgumentException("Tài khoản không tồn tại");
            }

            Optional<Voucher> voucherOpt = voucherDAO.findById(voucherId);
            if (voucherOpt.isEmpty()) {
                throw new IllegalArgumentException("Voucher không tồn tại");
            }

            UserVoucher userVoucher = new UserVoucher();
            userVoucher.setAccount(accountOpt.get());
            userVoucher.setVoucher(voucherOpt.get());
            userVoucher.setSavedDate(new Date());
            userVoucher.setIsUsed(true);
            userVoucher.setUsedDate(new Date());
            userVoucher.setUsageCount(1); // Đánh dấu đã dùng 1 lần
            return userVoucherDAO.save(userVoucher);
        }
    }

    @Override
    public List<UserVoucher> getUserVouchersByUsername(String username) {
        return userVoucherDAO.findByAccountUsername(username);
    }
}

