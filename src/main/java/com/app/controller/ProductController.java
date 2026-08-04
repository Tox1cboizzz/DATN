package com.app.controller;

import java.util.*;
import java.util.stream.Collectors;

import com.app.dao.FeedbackDAO;
import com.app.dao.ProductSizeDAO;
import com.app.entity.FeedBacks;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.app.dao.ColorDAO;

import com.app.dao.CategoryDAO;
import com.app.dao.ProductDAO;
import com.app.entity.Category;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import com.app.service.CategoryService;
import com.app.service.ProductService;

import jakarta.servlet.http.HttpSession;

@Slf4j
@Controller
@RequestMapping("product")
public class ProductController {

	@Autowired
	ProductService productService;

	@Autowired
	CategoryService categoryService;

	@Autowired
	CategoryDAO cdao;

	@Autowired
	ProductDAO pdao;

	@Autowired
	ProductSizeDAO productSizeDAO;

	@Autowired
	FeedbackDAO feedbackDAO;

	@Autowired
	HttpSession session;

	@Autowired
	ColorDAO colorDAO;

	// Lưu giỏ hàng trong session
	@ModelAttribute("cart")
	public Map<String, Integer> getCart() {
		@SuppressWarnings("unchecked")
		Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
		if (cart == null) {
			cart = new HashMap<>();
			session.setAttribute("cart", cart);
		}
		return cart;
	}

	@ModelAttribute("categoryCounts")
	public Map<Category, Long> categoryCounts() {
		return categoryService.countProductsByCategory();
	}

	@RequestMapping("/list")
	public String list(Model model,
			@RequestParam("cid") Optional<String> cid,
			@RequestParam("sortType") Optional<String> sortType,
			@RequestParam("pageNo") Optional<String> pageNo,
			@RequestParam(defaultValue = "10") int pageSize) {
		Sort sort;
		Page<Product> page;

		if (sortType.isPresent() && sortType.get().equalsIgnoreCase("desc")) {
			sort = Sort.by(Sort.Direction.DESC, "price");
			model.addAttribute("sortType", "desc");
		} else if (sortType.isPresent() && sortType.get().equalsIgnoreCase("asc")) {
			sort = Sort.by(Sort.Direction.ASC, "price");
			model.addAttribute("sortType", "asc");
		} else {
			sort = Sort.by(Sort.Direction.ASC, "name");
		}

		int pageNum;
		try {
			pageNum = pageNo.map(Integer::parseInt).orElse(1);
		} catch (NumberFormatException e) {
			pageNum = 1;
		}

		Pageable pageable = PageRequest.of(pageNum - 1, pageSize, sort);

		if (cid.isPresent()) {
			try {
				Integer categoryId = Integer.parseInt(cid.get());
				session.setAttribute("categoryId", categoryId);
				page = pdao.findByCategoryId(categoryId, pageable);
				model.addAttribute("cname", cdao.getReferenceById(categoryId).getName());
				model.addAttribute("cid", categoryId);
			} catch (NumberFormatException e) {
				page = pdao.findAll(pageable);
				model.addAttribute("cname", "ALL");
			}
		} else {
			page = pdao.findAll(pageable);
			model.addAttribute("cname", "ALL");
		}

		model.addAttribute("page", page);
		model.addAttribute("newArrivals",
				pdao.findAll(PageRequest.of(0, 4, Sort.by("createDate").descending())).getContent());
		model.addAttribute("bestSellers",
				pdao.findAll(PageRequest.of(0, 4, Sort.by("price").descending())).getContent());
		model.addAttribute("categoryCounts", cdao.findAll().stream()
				.map(c -> new AbstractMap.SimpleEntry<>(c, pdao.countByCategoryId(c.getId())))
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
		return "product/list";
	}

	@RequestMapping("/filter")
	public String filter(Model model,
			@RequestParam("fromPrice") Optional<Double> fromPrice,
			@RequestParam("toPrice") Optional<Double> toPrice,
			@RequestParam("categoryIds") Optional<List<String>> categoryIds,
			@RequestParam("cid") Optional<String> cid,
			@RequestParam("sortType") Optional<String> sortType,
			@RequestParam("pageNo") Optional<String> pageNo,
			@RequestParam(defaultValue = "10") int pageSize) {
		Sort sort;
		if (sortType.isPresent() && sortType.get().equalsIgnoreCase("desc")) {
			sort = Sort.by(Sort.Direction.DESC, "price");
			model.addAttribute("sortType", "desc");
		} else if (sortType.isPresent() && sortType.get().equalsIgnoreCase("asc")) {
			sort = Sort.by(Sort.Direction.ASC, "price");
			model.addAttribute("sortType", "asc");
		} else {
			sort = Sort.by(Sort.Direction.ASC, "name");
		}

		int pageNum;
		try {
			pageNum = pageNo.map(Integer::parseInt).orElse(1);
		} catch (NumberFormatException e) {
			pageNum = 1;
		}

		Pageable pageable = PageRequest.of(pageNum - 1, pageSize, sort);
		Page<Product> page;
		if (categoryIds.isPresent() && !categoryIds.get().isEmpty()) {
			List<Integer> categoryIdList = categoryIds.get().stream()
					.map(Integer::parseInt)
					.collect(Collectors.toList());
			page = pdao.findByPriceRangeAndCategoryIds(
					fromPrice.orElse(0.0),
					toPrice.orElse(Double.MAX_VALUE),
					categoryIdList,
					pageable);
			model.addAttribute("cname", "Filtered Results");
		} else if (cid.isPresent()) {
			try {
				Integer categoryId = Integer.parseInt(cid.get());
				page = pdao.findByPriceRangeAndCategoryIds(
						fromPrice.orElse(0.0),
						toPrice.orElse(Double.MAX_VALUE),
						Collections.singletonList(categoryId),
						pageable);
				model.addAttribute("cname", cdao.getReferenceById(categoryId).getName());
				model.addAttribute("cid", categoryId);
			} catch (NumberFormatException e) {
				page = pdao.findByPriceRange(
						fromPrice.orElse(0.0),
						toPrice.orElse(Double.MAX_VALUE),
						pageable);
				model.addAttribute("cname", "Filtered Results");
			}
		} else {
			page = pdao.findByPriceRange(
					fromPrice.orElse(0.0),
					toPrice.orElse(Double.MAX_VALUE),
					pageable);
			model.addAttribute("cname", "Filtered Results");
		}

		model.addAttribute("page", page);
		model.addAttribute("categoryCounts", cdao.findAll().stream()
				.map(c -> new AbstractMap.SimpleEntry<>(c, pdao.countByCategoryId(c.getId())))
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
		return "product/list";
	}

	@RequestMapping("search")
	public String search(Model model,
			@RequestParam("name") String name,
			@RequestParam("pageNo") Optional<String> pageNo,
			@RequestParam(defaultValue = "10") int pageSize,
			@RequestParam("sortType") Optional<String> sortType) {
		Sort sort;
		if (sortType.isPresent() && sortType.get().equalsIgnoreCase("desc")) {
			sort = Sort.by(Sort.Direction.DESC, "price");
			model.addAttribute("sortType", "desc");
		} else if (sortType.isPresent() && sortType.get().equalsIgnoreCase("asc")) {
			sort = Sort.by(Sort.Direction.ASC, "price");
			model.addAttribute("sortType", "asc");
		} else {
			sort = Sort.by(Sort.Direction.ASC, "name");
		}

		int pageNum;
		try {
			pageNum = pageNo.map(Integer::parseInt).orElse(1);
		} catch (NumberFormatException e) {
			pageNum = 1;
		}

		Pageable pageable = PageRequest.of(pageNum - 1, pageSize, sort);
		Page<Product> page = pdao.findByName("%" + name + "%", pageable);

		model.addAttribute("page", page);
		model.addAttribute("cname", name.isEmpty() ? "ALL" : name);
		model.addAttribute("searchTerm", name);
		model.addAttribute("categoryCounts", cdao.findAll().stream()
				.map(c -> new AbstractMap.SimpleEntry<>(c, pdao.countByCategoryId(c.getId())))
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
		return "product/list";
	}

	@GetMapping("{id}")
	public String detail(@PathVariable Integer id, Model model) {
		Optional<Product> productOpt = pdao.findById(id);
		if (!productOpt.isPresent()) {
			return "redirect:/error";
		}
		Product product = productOpt.get();
		Pageable pageable = PageRequest.of(0, 5);
		Page<Product> relatedProducts = pdao.findByCategoryId(product.getCategory().getId(), pageable);
		List<ProductSize> sizes = pdao.findSizesByProductId(id);
		sizes.sort(Comparator.comparingInt(ProductSize::getQuantity).reversed());
		List<FeedBacks> reviews = feedbackDAO.findByProductId(id);
		Double averageRating = feedbackDAO.calculateAverageRating(id).orElse(0.0);

		String description = product.getDescription();
		if (description != null) {
			description = "- "
					+ description.replaceAll("\\.\\s*", ".- ").replaceAll("- $", "").replaceAll("\\.", "<br>");
		}

		// Lấy danh sách màu duy nhất từ các size của sản phẩm
		List<com.app.entity.Color> colors = sizes.stream()
				.map(ProductSize::getColor)
				.filter(java.util.Objects::nonNull)
				.distinct()
				.collect(Collectors.toList());

		model.addAttribute("product", product);
		model.addAttribute("sizes", sizes);
		model.addAttribute("colors", colors);
		model.addAttribute("relatedProducts", relatedProducts);
		model.addAttribute("reviews", reviews);
		model.addAttribute("averageRating", averageRating);
		model.addAttribute("formattedDescription", description != null ? description : "");
		return "product/detail";
	}

}
