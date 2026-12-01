package com.app.service;

import com.app.dto.VoucherValidationResult;
import com.app.entity.Voucher;

import java.util.List;
import java.util.Optional;

public interface VoucherService {

    // CRUD operations
    List<Voucher> findAll();

    Optional<Voucher> findById(Integer id);

    Voucher create(Voucher voucher);

    Voucher update(Voucher voucher);

    void delete(Integer id);

    // Soft delete - set status to false instead of hard delete
    void softDelete(Integer id);

    // Restore deleted voucher
    void restore(Integer id);

    // Business logic
    Optional<Voucher> findByCode(String code);

    VoucherValidationResult validateVoucher(String code, Double orderAmount);

    // Validate voucher with username to check if user has already used saved voucher
    VoucherValidationResult validateVoucher(String code, Double orderAmount, String username);

    Double calculateDiscount(String code, Double orderAmount);

    void incrementUsageCount(Integer voucherId);

    List<Voucher> findActiveVouchers();

    /** Voucher đang hoạt động mà user được phép thấy (voucher VIP chỉ hiện với khách VIP). */
    List<Voucher> findActiveVouchersFor(String username);

    // Auto-expire expired vouchers
    void checkAndExpireVouchers();
}

