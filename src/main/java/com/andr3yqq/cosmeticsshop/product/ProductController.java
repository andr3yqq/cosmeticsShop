package com.andr3yqq.cosmeticsshop.product;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductMapper productMapper;

    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse createdProduct = productMapper.toProductResponse(productService.createProduct(request));
        return ResponseEntity.ok().body(createdProduct);
    }

    @PutMapping("/update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> updateProduct(@Valid @RequestBody UpdateProductRequest request) {
        ProductResponse updatedProduct = productMapper.toProductResponse(productService.updateProduct(request));
        return ResponseEntity.ok().body(updatedProduct);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> allProducts(Pageable pageable) {
        Page<ProductResponse> products = productService.getAllProducts(pageable)
                .map(productMapper::toProductResponse);
        return ResponseEntity.ok().body(products);
    }

    @GetMapping("/brand/{brand}")
    public ResponseEntity<Page<ProductResponse>> allProductsByBrand(@PathVariable String brand, Pageable pageable) {
        Page<ProductResponse> products = productService.getProductsByBrand(brand, pageable)
                .map(productMapper::toProductResponse);
        return ResponseEntity.ok().body(products);
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<Page<ProductResponse>> allProductsByCategory(@PathVariable String category, Pageable pageable) {
        Page<ProductResponse> products = productService.getProductsByCategory(category, pageable)
                .map(productMapper::toProductResponse);
        return ResponseEntity.ok().body(products);
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<Page<ProductResponse>> allProductsByName(@PathVariable String name, Pageable pageable) {
        Page<ProductResponse> products = productService.getProductsByName(name, pageable)
                .map(productMapper::toProductResponse);
        return ResponseEntity.ok().body(products);
    }
}
