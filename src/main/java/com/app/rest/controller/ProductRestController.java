package com.app.rest.controller;

import java.util.List;
import java.util.stream.Collectors;

import com.app.dto.ProductTableDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.dao.ProductDAO;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import com.app.service.ProductService;

@Slf4j
@CrossOrigin("*")
@RestController
@RequestMapping("/rest/products")
public class ProductRestController {

	@Autowired
	ProductService productService;

	@Autowired
	ProductDAO pdao;

	// Lấy một sản phẩm theo ID
	@GetMapping("{id}")
	public ResponseEntity<Product> getOne(@PathVariable("id") Integer id) {
		try {
			Product product = productService.findById(id).orElseThrow(
					() -> new RuntimeException("Product not found"));
			if (product == null) {
				return ResponseEntity.notFound().build();
			}
			return ResponseEntity.ok(product);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Lấy tất cả sản phẩm (phân trang, sắp xếp) - Trả về ProductTableDTO
	@GetMapping
	public ResponseEntity<Page<ProductTableDTO>> getAll(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "1000") int size,
			@RequestParam(defaultValue = "id,desc") String[] sort) {
		try {
			Sort sortObj = Sort.by(sort[0].split(",")[0]).ascending();
			if (sort[0].split(",").length > 1 &&
					sort[0].split(",")[1].equalsIgnoreCase("desc")) {
				sortObj = Sort.by(sort[0].split(",")[0]).descending();
			}

			Pageable pageable = PageRequest.of(page, size, sortObj);
			Page<ProductTableDTO> products = pdao.findAllForTable(pageable);
			return ResponseEntity.ok(products);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Tạo sản phẩm mới
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Product product) {
        try {
            if (product.getName() == null || product.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Vui lòng nhập tên sản phẩm!"));
            }

            if (product.getBrand() == null || product.getBrand().getId() == null) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Vui lòng chọn thương hiệu!"));
            }

            if (product.getPrice() == null || product.getPrice() < 0) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Giá sản phẩm không hợp lệ!"));
            }

            // Chuẩn hóa tên sản phẩm
            product.setName(product.getName().trim());

            // Kiểm tra trùng tên trong cùng thương hiệu
            boolean exists = pdao.existsByNameIgnoreCaseAndBrand_Id(
                    product.getName(),
                    product.getBrand().getId()
            );

            if (exists) {
                return ResponseEntity.status(409)
                        .body(java.util.Map.of(
                                "message", "Sản phẩm đã tồn tại trong thương hiệu này!"
                        ));
            }

            Product newProduct = productService.create(product);
            return ResponseEntity.ok(newProduct);

        } catch (Exception e) {
            log.error("Lỗi tạo sản phẩm: ", e);
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("message", "Lỗi khi thêm sản phẩm!"));
        }
    }

	// Cập nhật sản phẩm
    @PutMapping("{id}")
    public ResponseEntity<?> update(
            @PathVariable("id") Integer id,
            @RequestBody Product product) {

        try {
            Product existingProduct = productService.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (product.getName() == null || product.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Vui lòng nhập tên sản phẩm!"));
            }

            if (product.getBrand() == null || product.getBrand().getId() == null) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Vui lòng chọn thương hiệu!"));
            }

            if (product.getPrice() == null || product.getPrice() < 0) {
                return ResponseEntity.badRequest()
                        .body(java.util.Map.of("message", "Giá sản phẩm không hợp lệ!"));
            }

            product.setName(product.getName().trim());

            // Kiểm tra trùng tên + thương hiệu, loại trừ sản phẩm đang cập nhật
            boolean exists = pdao.existsByNameIgnoreCaseAndBrand_IdAndIdNot(
                    product.getName(),
                    product.getBrand().getId(),
                    id
            );

            if (exists) {
                return ResponseEntity.status(409)
                        .body(java.util.Map.of(
                                "message", "Sản phẩm đã tồn tại trong thương hiệu này!"
                        ));
            }

            product.setId(id);

            Product updatedProduct = productService.update(product);
            return ResponseEntity.ok(updatedProduct);

        } catch (Exception e) {
            log.error("Lỗi cập nhật sản phẩm: ", e);
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("message", "Lỗi khi cập nhật sản phẩm!"));
        }
    }

    // Xóa sản phẩm
    @DeleteMapping("{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Integer id) {
        try {
            if (!productService.findById(id).isPresent()) {
                return ResponseEntity.notFound().build();
            }

            boolean deleted = productService.delete(id);
            return ResponseEntity.ok(java.util.Map.of(
                    "message", deleted
                            ? "Xóa sản phẩm thành công!"
                            : "Sản phẩm đã có đơn hàng/đánh giá nên không thể xóa hẳn. Đã chuyển sang trạng thái Ngừng bán.",
                    "softDeleted", !deleted));

        } catch (Exception e) {
            log.error("Lỗi xóa sản phẩm ID {}: ", id, e);

            return ResponseEntity.internalServerError().body(
                    java.util.Map.of(
                            "message", "Không thể xóa sản phẩm: " + e.getMessage()
                    )
            );
        }
    }

	// Lấy kích thước của sản phẩm
	@GetMapping("{id}/sizes")
	public ResponseEntity<List<ProductSize>> getSizesByProduct(@PathVariable("id") Integer id) {
		try {
			List<ProductSize> sizes = productService.findSizesByProductId(id);
			if (sizes == null || sizes.isEmpty()) {
				return ResponseEntity.ok(List.of()); // Trả về list rỗng thay vì 404
			}
			return ResponseEntity.ok(sizes);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Lấy kích thước của sản phẩm
	@GetMapping("size/{id}")

	public List<ProductSize> getSizes(@PathVariable Integer id) {

		return pdao.findSizesByProductId(id);

	}

	// Tìm kiếm sản phẩm
	@GetMapping("/search")
	public ResponseEntity<Page<Product>> search(
			@RequestParam("name") String name,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "name,asc") String[] sort) {
		try {
			Sort sortObj = Sort.by(sort[0].split(",")[0]).ascending();
			if (sort[0].split(",").length > 1 && sort[0].split(",")[1].equalsIgnoreCase("desc")) {
				sortObj = Sort.by(sort[0].split(",")[0]).descending();
			}
			Pageable pageable = PageRequest.of(page, size, sortObj);
			Page<Product> products = pdao.findByName("%" + name + "%", pageable);
			return ResponseEntity.ok(products);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Lọc sản phẩm theo danh mục
	@GetMapping("/category/{categoryId}")
	public ResponseEntity<Page<Product>> getByCategory(
			@PathVariable("categoryId") int categoryId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "name,asc") String[] sort) {
		try {
			Sort sortObj = Sort.by(sort[0].split(",")[0]).ascending();
			if (sort[0].split(",").length > 1 && sort[0].split(",")[1].equalsIgnoreCase("desc")) {
				sortObj = Sort.by(sort[0].split(",")[0]).descending();
			}
			Pageable pageable = PageRequest.of(page, size, sortObj);
			Page<Product> products = pdao.findByCategoryId(categoryId, pageable);
			return ResponseEntity.ok(products);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Lọc sản phẩm theo khoảng giá
	@GetMapping("/filter/price")
	public ResponseEntity<Page<Product>> filterByPrice(
			@RequestParam(required = false) Double minPrice,
			@RequestParam(required = false) Double maxPrice,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "name,asc") String[] sort) {
		try {
			Sort sortObj = Sort.by(sort[0].split(",")[0]).ascending();
			if (sort[0].split(",").length > 1 && sort[0].split(",")[1].equalsIgnoreCase("desc")) {
				sortObj = Sort.by(sort[0].split(",")[0]).descending();
			}
			Pageable pageable = PageRequest.of(page, size, sortObj);
			Page<Product> products = pdao.findByPriceBetween(
					minPrice != null ? minPrice : 0.0,
					maxPrice != null ? maxPrice : Double.MAX_VALUE,
					pageable);
			return ResponseEntity.ok(products);
		} catch (Exception e) {
			return ResponseEntity.badRequest().build();
		}
	}

	// Xóa toàn bộ sản phẩm và các khóa ngoại liên quan
	@GetMapping("/clear-all")
	public ResponseEntity<String> deleteAllProducts() {
		try {
			productService.deleteAllProducts();
			return ResponseEntity.ok("Deleted all products successfully");
		} catch (Exception e) {
			return ResponseEntity.badRequest().body("Lỗi: " + e.getMessage());
		}
	}

	@PostMapping("/global-discount")
	public ResponseEntity<java.util.Map<String, String>> applyGlobalDiscount(
			@RequestParam("rate") java.math.BigDecimal rate) {
		try {
			if (rate.compareTo(java.math.BigDecimal.ZERO) < 0 || rate.compareTo(java.math.BigDecimal.ONE) > 0) {
				return ResponseEntity.badRequest().body(
						java.util.Collections.singletonMap("message", "Tỉ lệ giảm giá không hợp lệ. Phải từ 0 đến 1."));
			}
			pdao.updateGlobalDiscount(rate);
			return ResponseEntity.ok(
					java.util.Collections.singletonMap("message", "Áp dụng giảm giá thành công cho toàn hệ thống!"));
		} catch (Exception e) {
			log.error("Global discount error: ", e);
			return ResponseEntity.badRequest()
					.body(java.util.Collections.singletonMap("message", "Lỗi: " + e.getMessage()));
		}
	}
}