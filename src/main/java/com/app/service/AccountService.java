package com.app.service;

import java.util.List;

import com.app.entity.Account;

public interface AccountService {
	List<Account> search(String keyword);


	Account findById(String username);
	
	List<Account> findAll();

	List<Account> getAdministrators();

	Account signUP(Account account);

	Integer countUserCurrentDay();

	boolean existsByUsername(String username);

	boolean existsByEmail(String email);

	boolean existsBySdt(String Sdt);
	Account findByUsername(String username);

    void delete(String username, String currentUser);
}
