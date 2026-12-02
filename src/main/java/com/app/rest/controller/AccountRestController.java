package com.app.rest.controller;

import java.util.*;

import com.app.dao.RoleDAO;
import com.app.dto.AccountDTO;
import com.app.entity.Authority;
import com.app.entity.Role;
import com.app.service.AuthorityService;
import com.app.service.RoleService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.app.entity.Account;

import com.app.service.AccountService;

@CrossOrigin("*")
@RestController
@RequestMapping("/rest/accounts")
public class AccountRestController {

	
	@Autowired
	AccountService accountService;
	@Autowired
	RoleDAO roleDAO;
	@Autowired
	PasswordEncoder passwordEncoder;

	@Autowired
	AuthorityService authorityService;

	@GetMapping
	public List<Account> getAccounts(@RequestParam("admin")Optional<Boolean> admin){
		if (admin.orElse(false)) {
			return accountService.getAdministrators();
		}
		return accountService.findAll();
	}

	@GetMapping("/signupCurrentDay")
	public Integer signupCurrentDay() {
		return accountService.countUserCurrentDay();
	}

	@GetMapping("profile")
	public Account getMethodName(@RequestParam Optional<String> username) {
		return accountService.findById(username.get());
	}
	@PostMapping()  // phải đúng với URL frontend gọi
	public ResponseEntity<?> createQuickAccount(@RequestBody Account account) {

		// 1. Kiểm tra trùng SDT
		if (accountService.existsBySdt(account.getSdt())) {
			return ResponseEntity.badRequest()
					.body(Collections.singletonMap("message", "Số điện thoại đã tồn tại!"));
		}

		// 2. Set các giá trị bắt buộc
		account.setUsername(account.getSdt());                    // username = sdt
		account.setPassword(passwordEncoder.encode("123"));       // mật khẩu mặc định = 123
		account.setCreateDate(new Date());

		// 3. Lưu Account trước (phải lưu trước mới có username để gán Authority)
		Account savedAccount = accountService.signUP(account);  // hoặc accountService.save(account)

		// 4. TỰ ĐỘNG GÁN QUYỀN "CUS" (hoặc "CUSTOMER" tùy bạn đặt)
		Role customerRole = roleDAO.findById("CUS")
				.orElseThrow(() -> new RuntimeException("Role CUS không tồn tại trong DB!"));

		Authority authority = new Authority();
		authority.setAccount(savedAccount);
		authority.setRole(customerRole);
		authorityService.create(authority); // lưu quyền

		// 5. Trả về account đầy đủ (có authorities nếu cần)
		return ResponseEntity.ok(savedAccount);
	}

  @GetMapping("/search")
    public List<Account> search(@RequestParam("keyword") String keyword) {
        return accountService.search(keyword);
    }


    @DeleteMapping("/{username}")
    public ResponseEntity<?> delete(@PathVariable("username") String username, HttpServletRequest request) {
        try {
            accountService.delete(username, request.getRemoteUser());
            return ResponseEntity.ok(Map.of("message", "Xóa khách hàng thành công!"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(Map.of("message", e.getMessage()));
        }
    }

//	@PutMapping("update")
//	public void updateUser(@RequestBody Account account) {
//		 accountService.signUP(account);
//		 accService.updateAccount(account);
//	}

}
