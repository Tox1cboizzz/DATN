package com.app.service;

import com.app.entity.ProductSize;

public interface ProductSizeService {
    ProductSize create(ProductSize product);
    ProductSize update(ProductSize product);

    void delete(Integer id);
}
