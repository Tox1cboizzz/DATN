package com.app.controller;

import java.util.Date;

import com.app.entity.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.app.entity.Account;
import com.app.entity.Authority;
import com.app.service.AccountService;
import com.app.service.AuthorityService;
import com.app.service.RoleService;

@Controller
public class SecurityController {

	@Autowired
	private AccountService accountService;

	@Autowired
	private AuthorityService authorityService;

	@Autowired
	private RoleService roleService;


	@Autowired
	private PasswordEncoder passwordEncoder;

	@GetMapping("login/form")
	public String signUp(Model model) {
		model.addAttribute("account", new Account());
		return "login/loginform-d";
	}

	@GetMapping("/login/signup")
	public String showSignupForm(@RequestParam(value = "error", required = false) String error,
								 Model model) {
		if ("passwordMismatch".equals(error)) {
			model.addAttribute("messageSignup", "Mật khẩu xác nhận không khớp");
		}
		model.addAttribute("account", new Account()); // Gắn object để binding với form
		return "login/loginform-d"; // Trả về view form đăng ký
	}
	@PostMapping("/login/signup")
	public String processSignup(@ModelAttribute Account account, Model model) {
		model.addAttribute("account", account); // Giữ lại dữ liệu người dùng nhập khi lỗi

		if (!account.getPassword().equals(account.getConfirmPassword())) {
			model.addAttribute("messageSignup", "Mật khẩu xác nhận không khớp");
			return "login/loginform-d";
		}

		// Kiểm tra username
		if (accountService.existsByUsername(account.getUsername())) {
			model.addAttribute("messageSignup", "Tên đăng nhập đã được sử dụng");
			return "login/loginform-d";
		}

		// Kiểm tra email
		if (accountService.existsByEmail(account.getEmail())) {
			model.addAttribute("messageSignup", "Email đã được sử dụng");
			return "login/loginform-d";
		}

		try {
			account.setCreateDate(new Date());

			Role role = roleService.findById("CUS");
			if (role == null) {
				model.addAttribute("messageSignup", "Vai trò 'CUS' không tồn tại.");
				return "login/loginform-d";
			}

			Authority auth = new Authority();
			auth.setAccount(account);
			auth.setRole(role);
			account.setPassword(passwordEncoder.encode(account.getPassword()));
			accountService.signUP(account); // Lưu tài khoản
			authorityService.create(auth);  // Gán quyền


			model.addAttribute("messageSignup", "Đăng ký thành công!");
			model.addAttribute("account", new Account()); // Reset form
			return "login/loginform-d";
		} catch (Exception ex) {
			model.addAttribute("messageSignup", "Đăng ký thất bại: " + ex.getMessage());
			return "login/loginform-d";
		}
	}

	@RequestMapping("/login/success")
	public String login(Model model) {
		model.addAttribute("message", "Success!");
		return "forward:/";
	}

	@RequestMapping("/login/error")
	public String error(Model model) {
		model.addAttribute("message", "Invaid username or password!");
		return "forward:/login/form";
	}

	@RequestMapping("/logout/success")
	public String logout(Model model) {
		model.addAttribute("message", "Logout success!");
		return "forward:/";
	}

	@RequestMapping("/unauthoried")
	public String unauthoried() {
		return "forward:/login/form";
	}

	@ResponseBody
	@GetMapping("/rest/authorities")
	public String abc() {
		return "Hello Director";
	}
}
