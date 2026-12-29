package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;

    @Override
    @Transactional
    public Product createProduct(CreateProductRequest request) {
        Brand brand = findBrand(request.brand());
        if (productRepository.findBySku(request.sku()) != null) {
            throw new ConflictException("Product with SKU " + request.sku() + " already exists");
        }
        Product product = new Product(
                request.sku(),
                brand,
                request.name(),
                request.description(),
                request.price(),
                request.availableStock(),
                parseEnum(ProductStatus.class, request.status(), "product status"),
                parseEnum(ProductCategory.class, request.category(), "product category")
        );
        
        product.setFeatures(request.features());
        
        if (request.images() != null) {
            List<Image> images = new ArrayList<>();
            for (ImageRequest imageRequest : request.images()) {
                Image image = new Image(null, imageRequest.imageUrl(), imageRequest.name(), imageRequest.type());
                image.setProduct(product);
                images.add(image);
            }
            product.setImages(images);
        }
        
        return productRepository.save(product);
    }

    @Override
    @Transactional
    public Product updateProduct(Long id, UpdateProductRequest request) {
        Brand brand = findBrand(request.brand());
        Product product = getProductById(id);
        product.setSku(request.sku());
        product.setBrand(brand);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setLastPrice(product.getPrice());
        product.setPrice(request.price());
        product.setAvailableStock(request.availableStock());
        product.setCategory(parseEnum(ProductCategory.class, request.category(), "product category"));
        product.setStatus(parseEnum(ProductStatus.class, request.status(), "product status"));
        
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        } else {
            product.getImages().clear();
        }

        if (request.images() != null) {
            for (ImageRequest imageRequest : request.images()) {
                Image image = new Image(null, imageRequest.imageUrl(), imageRequest.name(), imageRequest.type());
                image.setProduct(product);
                product.getImages().add(image);
            }
        }
        
        product.setFeatures(request.features());
        return productRepository.save(product);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        try {
            productRepository.delete(product);
            productRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Product " + id
                    + " is used in carts, orders or reviews and cannot be deleted. Set its status to DELISTED instead.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> searchProducts(ProductFilter filter, Pageable pageable) {
        List<Specification<Product>> specs = new ArrayList<>();
        if (StringUtils.hasText(filter.brand())) {
            specs.add(ProductSpecifications.hasBrand(filter.brand()));
        }
        if (StringUtils.hasText(filter.category())) {
            specs.add(ProductSpecifications.hasCategory(
                    parseEnum(ProductCategory.class, filter.category(), "product category")));
        }
        if (StringUtils.hasText(filter.q())) {
            specs.add(ProductSpecifications.nameContains(filter.q().trim()));
        }
        if (filter.minPrice() != null) {
            specs.add(ProductSpecifications.priceAtLeast(filter.minPrice()));
        }
        if (filter.maxPrice() != null) {
            specs.add(ProductSpecifications.priceAtMost(filter.maxPrice()));
        }
        Page<Product> products = productRepository.findAll(Specification.allOf(specs), pageable);
        loadCollections(products.getContent());
        return products;
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found with id: " + id));
        loadCollections(List.of(product));
        return product;
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductBySku(String sku) {
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new NotFoundException("Product not found with SKU: " + sku);
        }
        loadCollections(List.of(product));
        return product;
    }

    private void loadCollections(List<Product> products) {
        if (!products.isEmpty()) {
            productRepository.fetchImages(products);
            productRepository.fetchFeatures(products);
        }
    }

    private Brand findBrand(String name) {
        return brandRepository.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found with name: " + name));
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
