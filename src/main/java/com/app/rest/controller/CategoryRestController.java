package com.app.rest.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.app.entity.Category;
import com.app.service.CategoryService;


@CrossOrigin("*")
@RestController
@RequestMapping("/rest/categories")
public class CategoryRestController {

	@Autowired
	CategoryService categoryService;

	@GetMapping()
	public List<Category> getAll() {
		return categoryService.findAll();
	}

	@PostMapping()
	public Category create(@RequestBody Category category) {
		return categoryService.create(category);
	}

	@GetMapping("count")
	public List<Object[]> count() {
		return categoryService.getAllCategoriesWithCount();
	}
	@DeleteMapping("/{id}")
	public ResponseEntity<?> delete(@PathVariable int id) {
		try {
			boolean deleted = categoryService.delete(id);
			if (deleted) {
				return ResponseEntity.ok().body(new ApiResponse(true, "Xóa danh mục thành công!"));
			}
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ApiResponse(false, "Không tìm thấy danh mục với ID: " + id));
		} catch (IllegalStateException e) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(new ApiResponse(false, e.getMessage()));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ApiResponse(false, e.getMessage()));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(new ApiResponse(false, "Lỗi khi xóa danh mục: " + e.getMessage()));
		}
	}

	// Lớp ApiResponse để định dạng phản hồi
	public static class ApiResponse {
		private boolean success;
		private String message;

		public ApiResponse(boolean success, String message) {
			this.success = success;
			this.message = message;
		}

		public boolean isSuccess() {
			return success;
		}

		public String getMessage() {
			return message;
		}
	}
}
