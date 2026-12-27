package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.cart.Cart;
import com.andr3yqq.cosmeticsshop.cart.CartItem;
import com.andr3yqq.cosmeticsshop.cart.CartRepository;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductCategory;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.product.ProductStatus;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Two users race to buy the last unit of a product. Exactly one order may succeed.
 */
@Testcontainers
@SpringBootTest(properties = {
        "AUTH0_DOMAIN=https://test-auth0-domain/",
        "AUTH0_AUDIENCE=test-audience",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.jpa.show-sql=false"
})
class OrderServiceConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired private OrderService orderService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CartRepository cartRepository;

    @AfterEach
    void cleanUp() {
        orderRepository.deleteAll();
        cartRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();
    }

    @RepeatedTest(10)
    void twoConcurrentOrdersForLastUnit_onlyOneSucceeds() throws Exception {
        Product product = productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), "Brand", "Last Lipstick", "desc",
                new BigDecimal("15.0"), 1L, ProductStatus.IN_STOCK, ProductCategory.values()[0]));

        Long buyerA = createUserWithCart(product, 1);
        Long buyerB = createUserWithCart(product, 1);

        CyclicBarrier startTogether = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Order> a = pool.submit(() -> { startTogether.await(); return placeOrder(buyerA); });
            Future<Order> b = pool.submit(() -> { startTogether.await(); return placeOrder(buyerB); });

            List<Throwable> failures = new ArrayList<>();
            int successes = 0;
            for (Future<Order> f : List.of(a, b)) {
                try {
                    f.get(30, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException e) {
                    failures.add(e.getCause());
                }
            }

            assertEquals(1, successes, "exactly one buyer should get the last unit");
            assertEquals(1, failures.size());
            assertInstanceOf(ConflictException.class, failures.getFirst());

            Product reloaded = productRepository.findById(product.getId()).orElseThrow();
            assertEquals(0L, reloaded.getAvailableStock());
            assertEquals(ProductStatus.OUT_OF_STOCK, reloaded.getStatus());
            assertEquals(1, orderRepository.count());
        } finally {
            pool.shutdownNow();
        }
    }

    private Order placeOrder(Long userId) {
        return orderService.createOrder(userId, new CreateOrderRequest("CREDIT_CARD"));
    }

    private Long createUserWithCart(Product product, int quantity) {
        User user = userRepository.save(new User(
                UUID.randomUUID() + "@example.com", "First", "Last"));

        Cart cart = new Cart();
        cart.setUser(user);
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setMomentPrice(product.getPrice());
        cart.getCartItems().add(item);
        cartRepository.save(cart);

        return user.getId();
    }
}
