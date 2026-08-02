package com.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoucherValidationResult {
	private boolean valid;
	private String message;
	private Double discountAmount;
	private String discountType;
	
	public static VoucherValidationResult success(Double discountAmount, String discountType) {
		return new VoucherValidationResult(true, "Voucher hợp lệ", discountAmount, discountType);
	}
	
	public static VoucherValidationResult failure(String message) {
		return new VoucherValidationResult(false, message, null, null);
	}
}

