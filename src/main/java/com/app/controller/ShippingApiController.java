package com.app.controller;

import com.app.dto.ShippingRequest;
import com.app.dto.ShippingResult;
import com.app.entity.ShippingFee;
import com.app.repository.ShippingFeeRepository;
import com.app.service.ShippingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/shipping")
public class ShippingApiController {

    @Autowired
    private ShippingService shippingService;
    @Autowired
    private ShippingFeeRepository shippingFeeRepository;

    @PostMapping("/calculate")
    public ResponseEntity<ShippingResult> calculate(@RequestBody ShippingRequest req) {
        log.info(req.getProvince());
        ShippingResult result = shippingService.calculateShipping(
                req.getProvince(), req.getDistrict(), req.getSubtotal());
        return ResponseEntity.ok(result);
    }
    @GetMapping
    public List<ShippingFee> getAll() {
        return shippingFeeRepository.findAllByOrderByProvinceAscDistrictAsc();
    }

    @PutMapping("/{id}")
    public ShippingFee update(@PathVariable Long id, @RequestBody ShippingFee fee) {
        fee.setId(id);
        return shippingFeeRepository.save(fee);
    }

    @PostMapping
    public ShippingFee create(@RequestBody ShippingFee fee) {
        return shippingFeeRepository.save(fee);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        shippingFeeRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}