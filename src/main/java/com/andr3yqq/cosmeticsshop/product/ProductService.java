package com.andr3yqq.cosmeticsshop.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductService {
    Product createProduct(CreateProductRequest request);
    Product updateProduct(Long id, UpdateProductRequest request);
    void deleteProduct(Long id);
    Page<Product> searchProducts(ProductFilter filter, Pageable pageable);
    Product getProductById(Long id);
    Product getProductBySku(String sku);
}
