package com.andr3yqq.cosmeticsshop.review;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.brand.BrandRepository;
import com.andr3yqq.cosmeticsshop.order.Order;
import com.andr3yqq.cosmeticsshop.order.OrderItem;
import com.andr3yqq.cosmeticsshop.order.OrderRepository;
import com.andr3yqq.cosmeticsshop.order.OrderStatus;
import com.andr3yqq.cosmeticsshop.order.ShippingAddress;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductCategory;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.product.ProductStatus;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired private MockMvc mockMvc;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private UserRepository userRepository;

    private User buyer;
    private User otherBuyer;
    private Product cream;
    private Product shampoo;

    @BeforeEach
    void setUp() {
        buyer = saveUser("buyer");
        otherBuyer = saveUser("other");
        Brand brand = brandRepository.save(new Brand(null, "Loreal", null, null));
        cream = saveProduct("A", brand);
        shampoo = saveProduct("B", brand);
    }

    @AfterEach
    void cleanUp() {
        reviewRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        brandRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void deliveredOrder_allowsReview() throws Exception {
        saveOrder(buyer, cream, OrderStatus.DELIVERED);

        review(buyer, cream.getId(), "{\"rating\": 5, \"comment\": \"Great\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(cream.getId()))
                .andExpect(jsonPath("$.authorId").value(buyer.getId()))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("Great"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DELIVERED")
    void orderNotDelivered_isForbidden(OrderStatus status) throws Exception {
        saveOrder(buyer, cream, status);

        review(buyer, cream.getId(), "{\"rating\": 5}").andExpect(status().isForbidden());
    }

    @Test
    void deliveredOrderOfAnotherUserOrProduct_isForbidden() throws Exception {
        saveOrder(otherBuyer, cream, OrderStatus.DELIVERED);
        saveOrder(buyer, shampoo, OrderStatus.DELIVERED);

        review(buyer, cream.getId(), "{\"rating\": 5}").andExpect(status().isForbidden());
    }

    @Test
    void secondReview_isConflict_evenWithTwoDeliveredOrders() throws Exception {
        saveOrder(buyer, cream, OrderStatus.DELIVERED);
        saveOrder(buyer, cream, OrderStatus.DELIVERED);

        review(buyer, cream.getId(), "{\"rating\": 5}").andExpect(status().isCreated());
        review(buyer, cream.getId(), "{\"rating\": 1}").andExpect(status().isConflict());

        assertEquals(1, reviewRepository.count());
    }

    @Test
    void database_rejectsDuplicateReview() {
        reviewRepository.saveAndFlush(newReview());

        assertThrows(DataIntegrityViolationException.class, () -> reviewRepository.saveAndFlush(newReview()));
    }

    @Test
    void invalidRequests_areRejected() throws Exception {
        saveOrder(buyer, cream, OrderStatus.DELIVERED);

        review(buyer, cream.getId(), "{\"rating\": 0}").andExpect(status().isBadRequest());
        review(buyer, cream.getId(), "{\"rating\": 6}").andExpect(status().isBadRequest());
        review(buyer, cream.getId(), "{}").andExpect(status().isBadRequest());
        review(buyer, cream.getId(), "{\"rating\": 5, \"comment\": \"" + "x".repeat(256) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownProduct_isNotFound() throws Exception {
        review(buyer, 999_999L, "{\"rating\": 5}").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/products/999999/reviews")).andExpect(status().isNotFound());
    }

    @Test
    void anonymous_canReadButNotWrite() throws Exception {
        saveOrder(buyer, cream, OrderStatus.DELIVERED);
        review(buyer, cream.getId(), "{\"rating\": 4}").andExpect(status().isCreated());

        mockMvc.perform(get("/api/products/{id}/reviews", cream.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].rating").value(4));
        mockMvc.perform(post("/api/products/{id}/reviews", cream.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void productResponse_hasRoundedAverageRating() throws Exception {
        User third = saveUser("third");
        int rating = 4;
        for (User user : new User[]{buyer, otherBuyer, third}) {
            saveOrder(user, cream, OrderStatus.DELIVERED);
            review(user, cream.getId(), "{\"rating\": " + rating + "}").andExpect(status().isCreated());
            rating = 5;
        }

        mockMvc.perform(get("/api/products/{id}", cream.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.7));
        mockMvc.perform(get("/api/products").param("sort", "sku"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].averageRating").value(4.7))
                .andExpect(jsonPath("$.content[1].averageRating").isEmpty());
    }

    private ResultActions review(User user, Long productId, String body) throws Exception {
        return mockMvc.perform(post("/api/products/{id}/reviews", productId)
                .with(jwt().jwt(token -> token.subject(user.getAuth0Sub()))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Review newReview() {
        Review review = new Review();
        review.setAuthor(buyer);
        review.setProduct(cream);
        review.setRating(5);
        return review;
    }

    private User saveUser(String name) {
        User user = new User(name + "@example.com", "First", "Last");
        user.setAuth0Sub("auth0|" + name);
        return userRepository.save(user);
    }

    private Product saveProduct(String sku, Brand brand) {
        return productRepository.save(new Product(sku, brand, "Product " + sku, null, new BigDecimal("10.00"), 5L,
                ProductStatus.IN_STOCK, ProductCategory.SKINCARE));
    }

    private void saveOrder(User user, Product product, OrderStatus status) {
        Order order = new Order();
        order.setUser(user);
        order.setOrderNumber(UUID.randomUUID().toString());
        order.setPaymentMethod("CREDIT_CARD");
        order.setStatus(status);
        order.setTotalPrice(new BigDecimal("10.00"));
        order.setShippingAddress(new ShippingAddress("Street", null, "City", "State", "12345", "Country"));
        order.getOrderItems().add(new OrderItem(null, order, product, 1, new BigDecimal("10.00")));
        orderRepository.save(order);
    }
}
