package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductCategory;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.product.ProductStatus;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Parallel first requests for a user's cart must all get the same single cart.
 */
@Testcontainers
@SpringBootTest(properties = {
        "AUTH0_DOMAIN=https://test-auth0-domain/",
        "AUTH0_AUDIENCE=test-audience",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.jpa.show-sql=false"
})
class CartServiceConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired private CartService cartService;
    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BrandRepository brandRepository;

    @AfterEach
    void cleanUp() {
        cartRepository.deleteAll();
        productRepository.deleteAll();
        brandRepository.deleteAll();
        userRepository.deleteAll();
    }

    @RepeatedTest(10)
    void parallelCreateCart_createsOneCart() throws Exception {
        Long userId = createUser().getId();

        CyclicBarrier startTogether = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Cart> create = () -> { startTogether.await(); return cartService.createCart(userId); };
            Future<Cart> a = pool.submit(create);
            Future<Cart> b = pool.submit(create);

            assertEquals(a.get(30, TimeUnit.SECONDS).getId(), b.get(30, TimeUnit.SECONDS).getId());
            assertEquals(1, cartRepository.count());
        } finally {
            pool.shutdownNow();
        }
    }

    @RepeatedTest(10)
    void parallelAddOfSameProduct_keepsOneItemWithBothQuantities() throws Exception {
        Long productId = createProduct().getId();
        Long userId = createUser().getId();

        CyclicBarrier startTogether = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Cart> add = () -> {
                startTogether.await();
                return cartService.addItem(userId, new AddCartItemRequest(productId, 2));
            };
            Future<Cart> a = pool.submit(add);
            Future<Cart> b = pool.submit(add);
            a.get(30, TimeUnit.SECONDS);
            b.get(30, TimeUnit.SECONDS);

            List<CartItem> items = cartItemRepository.findAll();
            assertEquals(1, items.size());
            assertEquals(4, items.getFirst().getQuantity());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void itemChanges_arePersisted() {
        Long userId = createUser().getId();
        Cart cart = cartService.addItem(userId, new AddCartItemRequest(createProduct().getId(), 2));
        cartService.addItem(userId, new AddCartItemRequest(createProduct().getId(), 1));
        Long itemId = cart.getCartItems().getFirst().getId();

        cartService.updateItem(userId, itemId, new UpdateCartItemRequest(7));
        assertEquals(7, cartItemRepository.findById(itemId).orElseThrow().getQuantity());

        cartService.removeItem(userId, itemId);
        assertEquals(1, cartItemRepository.count());

        cartService.clearCart(userId);
        assertEquals(0, cartItemRepository.count());
    }

    @Test
    void secondCartForSameUser_isRejectedByDatabase() {
        User user = createUser();
        cartRepository.save(cartOf(user));

        assertThrows(DataIntegrityViolationException.class, () -> cartRepository.save(cartOf(user)));
    }

    private Cart cartOf(User user) {
        Cart cart = new Cart();
        cart.setUser(user);
        return cart;
    }

    private Product createProduct() {
        return productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), createBrand(), "Lipstick", "desc",
                new BigDecimal("15.0"), 1L, ProductStatus.IN_STOCK, ProductCategory.values()[0]));
    }

    private User createUser() {
        return userRepository.save(new User(
                UUID.randomUUID() + "@example.com", "First", "Last"));
    }

    private Brand createBrand() {
        return brandRepository.save(new Brand(null, "Brand-" + UUID.randomUUID(), null, null));
    }
}
