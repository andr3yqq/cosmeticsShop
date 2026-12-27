package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageDTO;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;

    @Override
    @Transactional
    public Product createProduct(ProductDTO productDTO) {
        if (brandRepository.findByName(productDTO.getBrand()).isEmpty()) {
            throw new IllegalArgumentException("Brand not found with name: " + productDTO.getBrand());
        }
        if (productRepository.findBySku(productDTO.getSku()) != null) {
            throw new ConflictException("Product with SKU " + productDTO.getSku() + " already exists");
        }
        Product product = new Product(
                productDTO.getSku(),
                productDTO.getBrand(),
                productDTO.getName(),
                productDTO.getDescription(),
                productDTO.getPrice(),
                productDTO.getAvailableStock(),
                parseEnum(ProductStatus.class, productDTO.getStatus(), "product status"),
                parseEnum(ProductCategory.class, productDTO.getCategory(), "product category")
        );
        
        product.setFeatures(productDTO.getFeatures());
        
        if (productDTO.getImages() != null) {
            List<Image> images = new ArrayList<>();
            for (ImageDTO imageDTO : productDTO.getImages()) {
                Image image = new Image(imageDTO.getId(), imageDTO.getImageUrl(), imageDTO.getName(), imageDTO.getType());
                image.setProduct(product);
                images.add(image);
            }
            product.setImages(images);
        }
        
        return productRepository.save(product);
    }

    @Override
    @Transactional
    public Product updateProduct(ProductDTO productDTO) {
        if (brandRepository.findByName(productDTO.getBrand()).isEmpty()) {
            throw new IllegalArgumentException("Brand not found with name: " + productDTO.getBrand());
        }
        Product product = getProductById(productDTO.getId());
        product.setSku(productDTO.getSku());
        product.setBrand(productDTO.getBrand());
        product.setName(productDTO.getName());
        product.setDescription(productDTO.getDescription());
        product.setLastPrice(product.getPrice());
        product.setPrice(productDTO.getPrice());
        product.setAvailableStock(productDTO.getAvailableStock());
        product.setCategory(parseEnum(ProductCategory.class, productDTO.getCategory(), "product category"));
        product.setStatus(parseEnum(ProductStatus.class, productDTO.getStatus(), "product status"));
        
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        } else {
            product.getImages().clear();
        }

        if (productDTO.getImages() != null) {
            for (ImageDTO imageDTO : productDTO.getImages()) {
                Image image = new Image(imageDTO.getId(), imageDTO.getImageUrl(), imageDTO.getName(), imageDTO.getType());
                image.setProduct(product);
                product.getImages().add(image);
            }
        }
        
        product.setFeatures(productDTO.getFeatures());
        return productRepository.save(product);
    }

    @Override
    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    @Override
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found with id: " + id));
    }

    @Override
    public Product getProductBySku(String sku) {
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new NotFoundException("Product not found with SKU: " + sku);
        }
        return product;
    }

    @Override
    public Page<Product> getProductsByBrand(String brand, Pageable pageable) {
        return productRepository.findAllByBrand(brand, pageable);
    }

    @Override
    public Page<Product> getProductsByCategory(String category, Pageable pageable) {
        ProductCategory productCategory = parseEnum(ProductCategory.class, category, "product category");
        return productRepository.findAllByCategory(productCategory, pageable);
    }

    @Override
    public Page<Product> getProductsByName(String name, Pageable pageable) {
        return productRepository.findAllByName(name, pageable);
    }

    // Enum.valueOf puts the fully qualified class name in its message, which would reach the client.
    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String label) {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value);
        }
    }
}
