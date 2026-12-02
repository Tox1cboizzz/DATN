package com.app.rest.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.dao.ProductSizeDAO;
import com.app.entity.ProductSize;
import com.app.service.ProductSizeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.ResponseEntity;


@CrossOrigin("*")
@RestController
@RequestMapping("/rest/productsize")
public class ProductSizeRestController {
  @Autowired
	ProductSizeService productSizeService;

  @Autowired
  ProductSizeDAO dao;

  @PostMapping()
  public ResponseEntity<?> create(@RequestBody ProductSize productsize) {
    try {
      return ResponseEntity.ok(productSizeService.create(productsize));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.badRequest().body(e.getMessage());
    }
  }

  @GetMapping()
  public List<ProductSize> getMethodName(@RequestParam String id) {
      return dao.findByProductId(Long.parseLong(id));
  }

  @PutMapping("update")
  public ResponseEntity<?> update(@RequestBody ProductSize productsize) {
    try {
      return ResponseEntity.ok(productSizeService.update(productsize));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.badRequest().body(e.getMessage());
    }
  }

    @DeleteMapping("delete/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Integer id) {
        try {
            productSizeService.delete(id);
            return ResponseEntity.ok(java.util.Map.of("message", "Xóa biến thể thành công!"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(java.util.Map.of("message", e.getMessage()));
        }
    }
}
