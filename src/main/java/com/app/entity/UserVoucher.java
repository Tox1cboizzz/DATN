package com.app.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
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
@Table(name = "user_vouchers")
public class UserVoucher implements Serializable {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Integer id;
	
	@ManyToOne
	@JoinColumn(name = "username", referencedColumnName = "username")
	@JsonIgnore
	Account account;
	
	@ManyToOne
	@JoinColumn(name = "voucher_id")
	Voucher voucher;
	
	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "saved_date")
	Date savedDate = new Date();
	
	@Column(name = "is_used")
	Boolean isUsed = false;
	
	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "used_date")
	Date usedDate;
	
	@Column(name = "usage_count")
	Integer usageCount = 0; // Số lần user đã sử dụng voucher này
}

