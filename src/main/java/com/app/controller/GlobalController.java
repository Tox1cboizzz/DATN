package com.app.controller;

import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.app.entity.Category;
import com.app.service.AccountService;
import com.app.service.CategoryService;
import com.app.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice

public class GlobalController {
	@Autowired
	AccountService accountService;

	@Autowired
	CategoryService categoryService;

	@SuppressWarnings("unchecked")
	@ModelAttribute
	public void addGlobalAttributes(Model model, HttpSession session) {
		Map<Integer, CartController.CartItem> cart = (Map<Integer, CartController.CartItem>) session
				.getAttribute("cart");
		int count = (cart != null) ? cart.size() : 0;
		model.addAttribute("cartCount", count);
	}

	// all controller have this ModelAttribute
	@ModelAttribute("name")
	String getFullName(HttpServletRequest request) {
		return request.getUserPrincipal() == null ? ""
				: accountService.findById(request.getUserPrincipal().getName()).getFullname();
	}

	@ModelAttribute("phone")
	String getPhone(HttpServletRequest request) {
		return request.getUserPrincipal() == null ? ""
				: accountService.findById(request.getUserPrincipal().getName()).getSdt();
	}

	@ModelAttribute("username")
	String getUsername(HttpServletRequest request) {
		return request.getUserPrincipal() == null ? ""
				: accountService.findById(request.getUserPrincipal().getName()).getUsername();
	}

	@ModelAttribute("address")
	String getAddress(HttpServletRequest request) {
		return request.getUserPrincipal() == null ? ""
				: accountService.findById(request.getUserPrincipal().getName()).getAddress();
	}

	@ModelAttribute("email")
	String getImage(HttpServletRequest request) {
		return request.getUserPrincipal() == null ? ""
				: accountService.findById(request.getUserPrincipal().getName()).getEmail();
	}

	@ModelAttribute("cates")
	List<Category> cates() {
		return categoryService.findAll();
	}
}
