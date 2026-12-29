package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private BrandRepository brandRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private CreateProductRequest createRequest;
    private UpdateProductRequest updateRequest;
    private Product product;
    private ImageRequest imageRequest;

    @BeforeEach
    void setUp() {
        imageRequest = new ImageRequest("http://example.com/image.jpg", "main", "jpg");
        
        createRequest = new CreateProductRequest("SKU-123", "Loreal", "Hydrating Cream", "Deep hydrating cream for face",
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", List.of(imageRequest), List.of("Organic", "Fragrance-free"));
        updateRequest = new UpdateProductRequest("SKU-123", "Loreal", "Hydrating Cream", "Deep hydrating cream for face",
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", List.of(imageRequest), List.of("Organic", "Fragrance-free"));

        product = new Product(
                "SKU-123",
                new Brand(1L, "Loreal", null, null),
                "Hydrating Cream",
                "Deep hydrating cream for face",
                new BigDecimal("25.99"),
                100L,
                ProductStatus.IN_STOCK,
                ProductCategory.SKINCARE
        );
        product.setId(1L);
        product.setFeatures(List.of("Organic", "Fragrance-free"));
        
        Image image = new Image(1L, "http://example.com/image.jpg", "main", "jpg");
        image.setProduct(product);
        product.setImages(new ArrayList<>(List.of(image)));
    }

    @Test
    void createProduct_Success() {
        when(brandRepository.findByName("Loreal")).thenReturn(Optional.of(new Brand()));
        when(productRepository.findBySku("SKU-123")).thenReturn(null);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        Product createdProduct = productService.createProduct(createRequest);

        assertNotNull(createdProduct);
        assertEquals(1L, createdProduct.getId());
        assertEquals("SKU-123", createdProduct.getSku());
        assertEquals(ProductStatus.IN_STOCK, createdProduct.getStatus());
        assertEquals(ProductCategory.SKINCARE, createdProduct.getCategory());
        assertEquals(2, createdProduct.getFeatures().size());
        assertEquals(1, createdProduct.getImages().size());
        assertEquals(createdProduct, createdProduct.getImages().getFirst().getProduct());

        verify(productRepository, times(1)).findBySku("SKU-123");
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void createProduct_Failure_DuplicateSku() {
        when(brandRepository.findByName("Loreal")).thenReturn(Optional.of(new Brand()));
        when(productRepository.findBySku("SKU-123")).thenReturn(product);

        assertThrows(ConflictException.class, () -> productService.createProduct(createRequest));
        verify(productRepository, times(1)).findBySku("SKU-123");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateProduct_Success() {
        when(brandRepository.findByName("Loreal")).thenReturn(Optional.of(new Brand()));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateProductRequest priceChange = new UpdateProductRequest("SKU-123", "Loreal", "Hydrating Cream",
                "Deep hydrating cream for face", new BigDecimal("29.99"), 100L, "SKINCARE", "IN_STOCK",
                List.of(imageRequest), List.of("Organic", "Fragrance-free", "Sensitive Skin"));

        Product updatedProduct = productService.updateProduct(1L, priceChange);

        assertNotNull(updatedProduct);
        assertEquals(new BigDecimal("29.99"), updatedProduct.getPrice());
        assertEquals(new BigDecimal("25.99"), updatedProduct.getLastPrice()); // Verify last price updated
        assertEquals(3, updatedProduct.getFeatures().size());
        assertEquals(1, updatedProduct.getImages().size());
        assertEquals(updatedProduct, updatedProduct.getImages().getFirst().getProduct());

        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void updateProduct_Failure_NotFound() {
        when(brandRepository.findByName("Loreal")).thenReturn(Optional.of(new Brand()));
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> productService.updateProduct(1L, updateRequest));
        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deleteProduct_NotFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> productService.deleteProduct(1L));
        verify(productRepository, never()).delete(any(Product.class));
    }

    @Test
    void getProductById_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Product foundProduct = productService.getProductById(1L);

        assertNotNull(foundProduct);
        assertEquals(1L, foundProduct.getId());
        verify(productRepository, times(1)).findById(1L);
    }

    @Test
    void getProductById_NotFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> productService.getProductById(1L));
        verify(productRepository, times(1)).findById(1L);
    }

    @Test
    void getProductBySku_Success() {
        when(productRepository.findBySku("SKU-123")).thenReturn(product);

        Product foundProduct = productService.getProductBySku("SKU-123");

        assertNotNull(foundProduct);
        assertEquals("SKU-123", foundProduct.getSku());
        verify(productRepository, times(1)).findBySku("SKU-123");
    }

    @Test
    void searchProducts_UnknownCategory_ThrowsException() {
        ProductFilter filter = new ProductFilter(null, "foo", null, null, null);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> productService.searchProducts(filter, PageRequest.of(0, 10)));

        assertEquals("Invalid product category: foo", e.getMessage());
    }
}
