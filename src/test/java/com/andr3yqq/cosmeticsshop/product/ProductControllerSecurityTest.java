package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import org.junit.jupiter.api.Assertions;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import com.andr3yqq.cosmeticsshop.config.SecurityConfig;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductController.class)
@ActiveProfiles("test")
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:3000,https://shop.example.com")
class ProductControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecurityConfig securityConfig;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductMapper productMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private CreateProductRequest createRequest;
    private UpdateProductRequest updateRequest;
    private ProductResponse response;
    private Product product;

    @BeforeEach
    void setUp() {
        createRequest = new CreateProductRequest("SKU-123", "Loreal", "Hydrating Cream", null,
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null);
        updateRequest = new UpdateProductRequest("SKU-123", "Loreal", "Hydrating Cream", null,
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null);
        response = new ProductResponse(1L, "SKU-123", "Loreal", "Hydrating Cream", null,
                new BigDecimal("25.99"), new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null, null, null, null);

        product = new Product(
                "SKU-123",
                new Brand(1L, "Loreal", null, null),
                "Hydrating Cream",
                "Deep hydrating cream",
                new BigDecimal("25.99"),
                100L,
                ProductStatus.IN_STOCK,
                ProductCategory.SKINCARE
        );
        product.setId(1L);
    }

    @Test
    void jwtAuthenticationConverter_ExtractsRolesAndScopes() {
        var converter = securityConfig.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "none")
                .claim("https://cosmetics-shop.com/roles", List.of("ADMIN"))
                .claim("scope", "read:products")
                .build();

        var token = converter.convert(jwt);
        var authorities = token.getAuthorities();

        boolean hasRoleAdmin = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean hasScopeRead = authorities.stream().anyMatch(a -> a.getAuthority().equals("SCOPE_read:products"));

        Assertions.assertTrue(hasRoleAdmin);
        Assertions.assertTrue(hasScopeRead);
    }

    @Test
    void jwtAuthenticationConverter_ExtractsCustomNamespaceRoles() {
        var converter = securityConfig.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "none")
                .claim("https://cosmetics-shop.com/roles", "ADMIN")
                .build();

        var token = converter.convert(jwt);
        var authorities = token.getAuthorities();

        boolean hasRoleAdmin = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        Assertions.assertTrue(hasRoleAdmin);
    }

    @Test
    void jwtAuthenticationConverter_IgnoresRolesFromOtherClaims() {
        var converter = securityConfig.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "none")
                .claim("roles", List.of("ADMIN"))
                .claim("permissions", List.of("ADMIN"))
                .claim("https://other.example.com/roles", List.of("ADMIN"))
                .build();

        var authorities = converter.convert(jwt).getAuthorities();

        Assertions.assertTrue(authorities.stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void getProducts_PublicAccess_Success() throws Exception {
        when(productService.searchProducts(any(ProductFilter.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk());
    }

    @Test
    void corsPreflight_ConfiguredOrigins_Allowed() throws Exception {
        for (String origin : List.of("http://localhost:3000", "https://shop.example.com")) {
            mockMvc.perform(options("/api/products")
                            .header(HttpHeaders.ORIGIN, origin)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
        }
    }

    @Test
    void corsPreflight_UnknownOrigin_ReturnsForbidden() throws Exception {
        mockMvc.perform(options("/api/products")
                        .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void createProduct_Anonymous_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createProduct_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createProduct_AdminRole_Success() throws Exception {
        when(productService.createProduct(any(CreateProductRequest.class))).thenReturn(product);
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(post("/api/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    void updateProduct_Anonymous_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateProduct_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/products/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateProduct_AdminRole_Success() throws Exception {
        when(productService.updateProduct(eq(1L), any(UpdateProductRequest.class))).thenReturn(product);
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(put("/api/products/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void getProductById_PublicAccess_Success() throws Exception {
        when(productService.getProductById(1L)).thenReturn(product);
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk());
    }

    @Test
    void deleteProduct_RequiresAdmin() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/products/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/products/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }
}
