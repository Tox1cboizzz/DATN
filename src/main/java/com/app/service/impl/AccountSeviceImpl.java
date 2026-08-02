package com.app.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.dao.AccountDAO;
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
}
