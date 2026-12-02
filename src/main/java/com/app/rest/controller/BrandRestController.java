package com.app.rest.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.app.entity.Brand;
import com.app.service.BrandService;

@CrossOrigin("*")
@RestController
@RequestMapping("/rest/brands")
public class BrandRestController {

	@Autowired
	BrandService brandService;

	@GetMapping()
	public List<Brand> getAll() {
		return brandService.findAll();
	}

	@PostMapping()
	public Brand create(@RequestBody Brand brand) {
		return brandService.create(brand);
	}

	@GetMapping("count")
	public List<Object[]> count() {
		return brandService.getAllBrandsWithCount();
	}

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            brandService.delete(id);
            return ResponseEntity.ok(Map.of("message", "Xóa thương hiệu thành công!"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(Map.of("message", e.getMessage()));
        }
    }
}
