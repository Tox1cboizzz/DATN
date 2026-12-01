package com.app.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "vouchers")
public class Voucher implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    @NotBlank(message = "Voucher code is required")
    @Size(min = 3, max = 50, message = "Code must be between 3 and 50 characters")
    @Column(unique = true, nullable = false, length = 50)
    String code;

    @Size(max = 255, message = "Name must not exceed 255 characters")
    String name;

    @NotNull(message = "Discount type is required")
    @Column(name = "discount_type", nullable = false, length = 20)
    String discountType; // "PERCENTAGE" hoặc "FIXED_AMOUNT"

    @NotNull(message = "Discount value is required")
    @Min(value = 0, message = "Discount value must be positive")
    @Column(name = "discount_value", nullable = false)
    Double discountValue;

    @Min(value = 0, message = "Min purchase must be positive")
    @Column(name = "min_purchase")
    Double minPurchase;

    @Min(value = 0, message = "Max discount must be positive")
    @Column(name = "max_discount")
    Double maxDiscount;

    @Temporal(TemporalType.DATE)
    @Column(name = "start_date")
    Date startDate;

    @Temporal(TemporalType.DATE)
    @NotNull(message = "End date is required")
    @Column(name = "end_date", nullable = false)
    Date endDate;

    @Column(name = "usage_limit")
    Integer usageLimit; // Tổng số lượt sử dụng cho tất cả users

    @Column(name = "used_count")
    Integer usedCount = 0; // Số lượt đã sử dụng (tổng)

    @Column(name = "max_usage_per_user")
    Integer maxUsagePerUser; // Số lần tối đa mỗi user được dùng. null = 1 lần, > 1 = nhiều lần

    @Column(name = "status")
    Boolean status = true; // true = hoạt động, false = không hoạt động

    @Column(name = "vip_only")
    Boolean vipOnly = false; // true = chỉ khách hàng VIP mới được dùng
}

