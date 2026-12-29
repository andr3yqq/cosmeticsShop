package com.andr3yqq.cosmeticsshop;

import com.andr3yqq.cosmeticsshop.address.AddressRequest;
import com.andr3yqq.cosmeticsshop.address.AddressRepository;
import com.andr3yqq.cosmeticsshop.address.AddressService;
import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.brand.BrandService;
import com.andr3yqq.cosmeticsshop.cart.*;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.image.ImageRequest;
import com.andr3yqq.cosmeticsshop.order.*;
import com.andr3yqq.cosmeticsshop.product.*;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import com.andr3yqq.cosmeticsshop.user.UserService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Entities are mapped to responses outside a transaction, as the controllers do with
 * open-in-view off, so a relation that was not loaded fails here with LazyInitializationException.
 */
@Testcontainers
@SpringBootTest(properties = {
        "AUTH0_DOMAIN=https://test-auth0-domain/",
        "AUTH0_AUDIENCE=test-audience",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class DataModelIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired private ProductService productService;
    @Autowired private ProductMapper productMapper;
    @Autowired private ProductRepository productRepository;
    @Autowired private BrandService brandService;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CartService cartService;
    @Autowired private CartMapper cartMapper;
    @Autowired private CartRepository cartRepository;
    @Autowired private OrderService orderService;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderRepository orderRepository;
    @Autowired private AddressService addressService;
    @Autowired private AddressRepository addressRepository;
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManagerFactory entityManagerFactory;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = userRepository.save(new User("buyer@example.com", "First", "Last")).getId();
        addressService.createAddressForUser(userId, address("Old Street"));
    }

    @AfterEach
    void cleanUp() {
        orderRepository.deleteAll();
        cartRepository.deleteAll();
        productRepository.deleteAll();
        brandRepository.deleteAll();
        userRepository.deleteAll();
        addressRepository.deleteAll();
    }

    @Test
    void productPage_isLoadedWithConstantNumberOfQueries() {
        for (int i = 0; i < 5; i++) {
            createProduct("SKU-" + i, "Brand-" + i);
        }
        ProductFilter all = new ProductFilter(null, null, null, null, null);

        List<ProductResponse> products = countQueries(3, () -> productService
                .searchProducts(all, PageRequest.of(0, 10)).map(productMapper::toProductResponse).getContent());

        assertEquals(5, products.size());
        for (ProductResponse product : products) {
            assertEquals(product.sku().replace("SKU", "Brand"), product.brand());
            assertEquals(2, product.images().size());
            assertEquals(List.of("Organic", "Vegan"), product.features());
            assertNotNull(product.createdAt());
            assertNotNull(product.updatedAt());
        }
    }

    @Test
    void singleProduct_isFullyLoaded() {
        Long id = createProduct("SKU-1", "Brand-1").id();

        ProductResponse found = productMapper.toProductResponse(productService.getProductById(id));

        assertEquals("Brand-1", found.brand());
        assertEquals(2, found.images().size());
        assertEquals(2, found.features().size());
    }

    @Test
    void updateProduct_keepsCreatedAtAndChangesUpdatedAt() {
        ProductResponse created = createProduct("SKU-1", "Brand-1");

        productService.updateProduct(created.id(), new UpdateProductRequest("SKU-1", "Brand-1", "New name", null,
                new BigDecimal("12.00"), 5L, "MAKEUP", "IN_STOCK", List.of(),
                new ArrayList<>(List.of("Vegan"))));
        ProductResponse updated = productMapper.toProductResponse(productService.getProductById(created.id()));

        assertEquals("New name", updated.name());
        assertEquals(List.of("Vegan"), updated.features());
        assertTrue(updated.images().isEmpty());
        assertEquals(created.createdAt().toEpochMilli(), updated.createdAt().toEpochMilli(), 1);
        assertTrue(updated.updatedAt().isAfter(created.updatedAt()));
    }

    @Test
    void deleteBrand_withProducts_isConflict() {
        createProduct("SKU-1", "Brand-1");
        Long brandId = brandRepository.findByName("Brand-1").orElseThrow().getId();

        assertThrows(ConflictException.class, () -> brandService.deleteBrand(brandId));
    }

    @Test
    void cart_isFullyLoadedByEveryOperation() {
        Long first = createProduct("SKU-1", "Brand-1").id();
        Long second = createProduct("SKU-2", "Brand-2").id();

        assertEquals(0, cartMapper.toCartResponse(cartService.createCart(userId)).cartItems().size());
        cartService.addItem(userId, new AddCartItemRequest(first, 1));
        CartResponse cart = cartMapper.toCartResponse(cartService.addItem(userId, new AddCartItemRequest(second, 2)));
        assertEquals(new BigDecimal("30.00"), cart.totalPrice());

        CartResponse read = cartMapper.toCartResponse(cartService.createCart(userId));
        assertEquals(new BigDecimal("30.00"), read.totalPrice());
        assertEquals(userId, read.userId());

        Long itemId = read.cartItems().getFirst().id();
        cartMapper.toCartResponse(cartService.updateItem(userId, itemId, new UpdateCartItemRequest(3)));
        assertEquals(1, cartMapper.toCartResponse(cartService.removeItem(userId, itemId)).cartItems().size());
    }

    @Test
    void orderPages_areLoadedWithConstantNumberOfQueries() {
        Long productId = createProduct("SKU-1", "Brand-1").id();
        for (int i = 0; i < 4; i++) {
            placeOrder(productId);
        }

        // The page is not full, so there is no count query.
        List<OrderResponse> mine = countQueries(2, () -> orderService
                .getOrdersByUserId(userId, PageRequest.of(0, 10)).map(orderMapper::toOrderResponse).getContent());
        List<OrderResponse> all = countQueries(2, () -> orderService
                .getAllOrders(PageRequest.of(0, 10)).map(orderMapper::toOrderResponse).getContent());

        assertEquals(4, mine.size());
        assertEquals(4, all.size());
        assertTrue(mine.stream().allMatch(order -> order.orderItems().size() == 1));
    }

    @Test
    void order_keepsAddressFromCheckout() {
        OrderResponse order = placeOrder(createProduct("SKU-1", "Brand-1").id());

        addressService.updateAddressForUser(userId, address("New Street"));
        addressService.deleteAddressForUser(userId);

        OrderResponse reloaded = orderMapper.toOrderResponse(orderService.getOrderById(order.id()));
        assertEquals("Old Street", reloaded.shippingAddress().streetLine1());
        assertEquals(1, orderMapper.toOrderResponse(orderService.cancelOrder(order.id())).orderItems().size());
    }

    @Test
    void createAddress_replacesPreviousOne() {
        addressService.createAddressForUser(userId, address("New Street"));

        assertEquals(1, addressRepository.count());
        assertEquals("New Street", addressService.getAddressForUser(userId).getStreetLine1());
    }

    @Test
    void deleteUser_withOrders_deactivatesAndKeepsOrders() {
        placeOrder(createProduct("SKU-1", "Brand-1").id());

        userService.deleteUser(userId);

        assertFalse(userRepository.findById(userId).orElseThrow().isActive());
        assertEquals(1, orderRepository.count());
    }

    private <T> T countQueries(int expected, Supplier<T> action) {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        T result = action.get();
        assertEquals(expected, statistics.getPrepareStatementCount(), "number of SQL statements");
        return result;
    }

    private OrderResponse placeOrder(Long productId) {
        cartService.addItem(userId, new AddCartItemRequest(productId, 1));
        return orderMapper.toOrderResponse(orderService.createOrder(userId, new CreateOrderRequest("CREDIT_CARD")));
    }

    private ProductResponse createProduct(String sku, String brand) {
        brandRepository.save(new Brand(null, brand, null, null));
        return productMapper.toProductResponse(productService.createProduct(new CreateProductRequest(
                sku, brand, "Cream", "desc", new BigDecimal("10.00"), 10L, "SKINCARE", "IN_STOCK",
                List.of(new ImageRequest("http://example.com/1.jpg", "1", "jpg"),
                        new ImageRequest("http://example.com/2.jpg", "2", "jpg")),
                List.of("Organic", "Vegan"))));
    }

    private static AddressRequest address(String street) {
        return new AddressRequest(street, null, "City", "State", "12345", "Country");
    }
}
