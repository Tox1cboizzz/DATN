package com.app.dao;

import com.app.entity.UserVoucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserVoucherDAO extends JpaRepository<UserVoucher, Integer> {
	
	Optional<UserVoucher> findByAccountUsernameAndVoucherId(String username, Integer voucherId);
	
	List<UserVoucher> findByAccountUsername(String username);
	
	List<UserVoucher> findByAccountUsernameAndIsUsed(String username, Boolean isUsed);
	
	boolean existsByAccountUsernameAndVoucherId(String username, Integer voucherId);
	
	@Query("SELECT uv FROM UserVoucher uv WHERE uv.account.username = :username AND uv.voucher.status = true")
	List<UserVoucher> findActiveByUsername(@Param("username") String username);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM UserVoucher uv WHERE uv.account.username = :username")
    void deleteAllByUsername(@Param("username") String username);
}

