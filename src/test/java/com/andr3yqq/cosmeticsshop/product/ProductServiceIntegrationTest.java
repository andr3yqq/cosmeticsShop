package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.cart.AddCartItemRequest;
import com.andr3yqq.cosmeticsshop.cart.CartRepository;
import com.andr3yqq.cosmeticsshop.cart.CartService;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(properties = {
        "AUTH0_DOMAIN=https://test-auth0-domain/",
        "AUTH0_AUDIENCE=test-audience",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.jpa.show-sql=false"
})
class ProductServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired private ProductService productService;
    @Autowired private ProductRepository productRepository;
    @Autowired private CartService cartService;
    @Autowired private CartRepository cartRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BrandRepository brandRepository;

    private Product cream;

    @BeforeEach
    void setUp() {
        cream = save("A", "Loreal", "Hydrating Cream", "10.00", ProductCategory.SKINCARE);
        save("B", "Loreal", "Shampoo 50% more", "20.00", ProductCategory.HAIRCARE);
        save("C", "Nivea", "Body cream", "30.00", ProductCategory.BODYCARE);
    }

    @AfterEach
    void cleanUp() {
        cartRepository.deleteAll();
        productRepository.deleteAll();
        brandRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void search_noFilters_returnsAll() {
        assertEquals(List.of("A", "B", "C"), search(null, null, null, null, null));
        assertEquals(List.of("A", "B", "C"), search("", "", " ", null, null));
    }

    @Test
    void search_singleFilters() {
        assertEquals(List.of("A", "B"), search("Loreal", null, null, null, null));
        assertEquals(List.of("B"), search(null, "HAIRCARE", null, null, null));
        assertEquals(List.of("B", "C"), search(null, null, null, "20", null));
        assertEquals(List.of("A", "B"), search(null, null, null, null, "20"));
    }

    @Test
    void search_nameIsPartialAndCaseInsensitive() {
        assertEquals(List.of("A", "C"), search(null, null, "CREAM", null, null));
    }

    @Test
    void search_likeWildcardsAreLiteral() {
        assertEquals(List.of("B"), search(null, null, "%", null, null));
        assertEquals(List.of(), search(null, null, "_", null, null));
        assertEquals(List.of(), search(null, null, "\\", null, null));
    }

    @Test
    void search_filtersAreCombined() {
        assertEquals(List.of("A"), search("Loreal", "SKINCARE", "cream", "5", "15"));
        assertEquals(List.of(), search("Nivea", null, "cream", null, "15"));
    }

    @Test
    void delete_removesProductWithImagesAndFeatures() {
        productService.deleteProduct(cream.getId());

        assertFalse(productRepository.existsById(cream.getId()));
    }

    @Test
    void delete_productInCart_isConflict() {
        User user = userRepository.save(new User("buyer@example.com", "First", "Last"));
        cartService.addItem(user.getId(), new AddCartItemRequest(cream.getId(), 1));

        assertThrows(ConflictException.class, () -> productService.deleteProduct(cream.getId()));
        assertTrue(productRepository.existsById(cream.getId()));
    }

    private Brand brandNamed(String name) {
        return brandRepository.findByName(name)
                .orElseGet(() -> brandRepository.save(new Brand(null, name, null, null)));
    }

    private List<String> search(String brand, String category, String q, String min, String max) {
        ProductFilter filter = new ProductFilter(brand, category, q,
                min == null ? null : new BigDecimal(min), max == null ? null : new BigDecimal(max));
        return productService.searchProducts(filter, PageRequest.of(0, 10, Sort.by("sku")))
                .map(Product::getSku).getContent();
    }

    private Product save(String sku, String brand, String name, String price, ProductCategory category) {
        Product product = new Product(sku, brandNamed(brand), name, "desc", new BigDecimal(price), 5L, ProductStatus.IN_STOCK, category);
        Image image = new Image(null, "http://example.com/" + sku + ".jpg", "main", "jpg");
        image.setProduct(product);
        product.setImages(new ArrayList<>(List.of(image)));
        product.setFeatures(new ArrayList<>(List.of("Organic")));
        return productRepository.save(product);
    }
}
