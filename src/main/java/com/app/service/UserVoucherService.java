package com.app.service;

import com.app.entity.UserVoucher;
import com.app.entity.Voucher;

import java.util.List;

public interface UserVoucherService {
	
	UserVoucher saveVoucher(String username, Integer voucherId);
	
	
	boolean isVoucherSaved(String username, Integer voucherId);
	
	List<Voucher> getSavedVouchers(String username);
	
	List<Voucher> getAvailableVouchersForUser(String username);
	
	void markVoucherAsUsed(String username, Integer voucherId);
	
	// Tạo hoặc đánh dấu UserVoucher đã dùng (dùng khi user dùng voucher mà không cần lưu trước)
	UserVoucher createOrMarkAsUsed(String username, Integer voucherId);
	
	// Lấy danh sách UserVoucher của user để hiển thị số lượt còn lại
	List<UserVoucher> getUserVouchersByUsername(String username);
}

