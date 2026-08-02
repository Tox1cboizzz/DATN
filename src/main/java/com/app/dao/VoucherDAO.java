package com.app.dao;

import java.util.Date;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.app.entity.Voucher;

@Repository
public interface VoucherDAO extends JpaRepository<Voucher, Integer> {
	
	Optional<Voucher> findByCode(String code);
	
	@Query("SELECT v FROM Voucher v WHERE v.code = :code AND v.status = true")
	Optional<Voucher> findActiveByCode(@Param("code") String code);
	
	// Find all vouchers including deleted (for admin)
	@Query("SELECT v FROM Voucher v ORDER BY v.id DESC")
	java.util.List<Voucher> findAllIncludingDeleted();
	
	// Find only active vouchers (exclude soft deleted)
	@Query("SELECT v FROM Voucher v WHERE v.status = true ORDER BY v.id DESC")
	java.util.List<Voucher> findAllActive();
	
	@Query("SELECT v FROM Voucher v WHERE v.code = :code AND v.status = true " +
		   "AND v.startDate <= :currentDate AND v.endDate >= :currentDate")
	Optional<Voucher> findValidByCode(@Param("code") String code, @Param("currentDate") Date currentDate);
	
	boolean existsByCode(String code);
}

