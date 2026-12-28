package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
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
        if (brandRepository.findByName(request.brand()).isEmpty()) {
            throw new IllegalArgumentException("Brand not found with name: " + request.brand());
        }
        if (productRepository.findBySku(request.sku()) != null) {
            throw new ConflictException("Product with SKU " + request.sku() + " already exists");
        }
        Product product = new Product(
                request.sku(),
                request.brand(),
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
        if (brandRepository.findByName(request.brand()).isEmpty()) {
            throw new IllegalArgumentException("Brand not found with name: " + request.brand());
        }
        Product product = getProductById(id);
        product.setSku(request.sku());
        product.setBrand(request.brand());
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
        return productRepository.findAll(Specification.allOf(specs), pageable);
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

    // Enum.valueOf puts the fully qualified class name in its message, which would reach the client.
    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String label) {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value);
        }
    }
}
