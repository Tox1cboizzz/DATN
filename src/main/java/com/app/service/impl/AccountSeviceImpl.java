package com.app.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import com.app.dao.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.entity.Account;
import com.app.service.AccountService;


@Service
public class AccountSeviceImpl implements AccountService {

	@Autowired
	AccountDAO adao;

	@Override
	public Account findById(String username) {
		// TODO Auto-generated method stub
		return adao.findById(username).get();
	}

	@Override
	public List<Account> findAll() {
		// TODO Auto-generated method stub
		return adao.findAll();
	}

	@Override
	public List<Account> getAdministrators() {
		// TODO Auto-generated method stub
		return adao.getAdministrators();
	}

	@Override
	public Account signUP(Account account) {
		// TODO Auto-generated method stub
		return adao.save(account);
	}

	@Override
	public Integer countUserCurrentDay() {
		return adao.numberOfUserCurrentDay(new Date());
	}

	@Override
	public boolean existsByUsername(String username) {
		return adao.existsByUsername(username);
	}

	@Override
	public boolean existsByEmail(String email) {
		return adao.existsByEmail(email);
	}

	@Override
	public boolean existsBySdt(String Sdt) {
		return false;
	}

	@Override
	public Account findByUsername(String username) {
		return adao.findByUsername(username);
	}

	 @Override
    public List<Account> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return adao.findAll();
        }
        return adao.findByFullnameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrSdtContainingIgnoreCase(
                keyword, keyword, keyword);
    }

    @Autowired
    OrderDAO odao;
    @Autowired
    AuthorityDAO audao;
    @Autowired
    FeedbackDAO fdao;
    @Autowired
    UserVoucherDAO uvdao;

    @Override
    @Transactional
    public void delete(String username, String currentUser) {
        if (username == null || !adao.existsById(username)) {
            throw new IllegalArgumentException("Khách hàng không tồn tại!");
        }
        if (username.equals(currentUser)) {
            throw new IllegalStateException("Bạn không thể tự xóa tài khoản đang đăng nhập!");
        }
        boolean isStaff = audao.findRoles(username).stream()
                .anyMatch(r -> r.equals("ADMIN") || r.equals("DIRE") || r.equals("STAF"));
        if (isStaff) {
            throw new IllegalStateException("Không thể xóa tài khoản quản trị / nhân viên!");
        }
        if (odao.existsByAccount_Username(username)) {
            throw new IllegalStateException("Không thể xóa: khách hàng này đã có đơn hàng!");
        }
        fdao.deleteAllByUsername(username);
        uvdao.deleteAllByUsername(username);
        audao.deleteAllByUsername(username);
        adao.deleteById(username);
    }
}
