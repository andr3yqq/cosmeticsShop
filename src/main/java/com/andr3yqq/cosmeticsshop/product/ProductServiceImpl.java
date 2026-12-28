package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageRequest;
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
    public Product updateProduct(UpdateProductRequest request) {
        if (brandRepository.findByName(request.brand()).isEmpty()) {
            throw new IllegalArgumentException("Brand not found with name: " + request.brand());
        }
        Product product = getProductById(request.id());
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
