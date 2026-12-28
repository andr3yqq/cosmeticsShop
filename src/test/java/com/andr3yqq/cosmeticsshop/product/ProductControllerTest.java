package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.test.context.ActiveProfiles;

@WebMvcTest(
    controllers = ProductController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
    }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
        createRequest = new CreateProductRequest("SKU-123", "Loreal", "Hydrating Cream", "Deep hydrating cream",
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null);
        updateRequest = new UpdateProductRequest(1L, "SKU-123", "Loreal", "Hydrating Cream", "Deep hydrating cream",
                new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null);
        response = new ProductResponse(1L, "SKU-123", "Loreal", "Hydrating Cream", "Deep hydrating cream",
                new BigDecimal("25.99"), new BigDecimal("25.99"), 100L, "SKINCARE", "IN_STOCK", null, null, null, null);

        product = new Product(
                "SKU-123",
                "Loreal",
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
    void createProduct_Success() throws Exception {
        when(productService.createProduct(any(CreateProductRequest.class))).thenReturn(product);
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(post("/api/products/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SKU-123"))
                .andExpect(jsonPath("$.name").value("Hydrating Cream"));
    }

    @Test
    void createProduct_Failure() throws Exception {
        when(productService.createProduct(any(CreateProductRequest.class))).thenThrow(new ConflictException("rejected"));

        mockMvc.perform(post("/api/products/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("rejected"));
    }

    @Test
    void updateProduct_Success() throws Exception {
        when(productService.updateProduct(any(UpdateProductRequest.class))).thenReturn(product);
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(put("/api/products/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SKU-123"));
    }

    @Test
    void updateProduct_Failure() throws Exception {
        when(productService.updateProduct(any(UpdateProductRequest.class))).thenThrow(new NotFoundException("rejected"));

        mockMvc.perform(put("/api/products/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("rejected"));
    }

    @Test
    void allProducts_Success() throws Exception {
        when(productService.getAllProducts(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("SKU-123"));
    }

    @Test
    void allProductsByBrand_Success() throws Exception {
        when(productService.getProductsByBrand(eq("Loreal"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products/brand/Loreal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].brand").value("Loreal"));
    }

    @Test
    void allProductsByCategory_Success() throws Exception {
        when(productService.getProductsByCategory(eq("SKINCARE"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products/category/SKINCARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].category").value("SKINCARE"));
    }

    @Test
    void allProductsByName_Success() throws Exception {
        when(productService.getProductsByName(eq("Hydrating Cream"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));
        when(productMapper.toProductResponse(any(Product.class))).thenReturn(response);

        mockMvc.perform(get("/api/products/name/Hydrating Cream"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Hydrating Cream"));
    }

    @Test
    void allProductsByCategory_UnknownCategory_ReturnsBadRequest() throws Exception {
        when(productService.getProductsByCategory(eq("foo"), any(Pageable.class)))
                .thenThrow(new IllegalArgumentException("Invalid product category: foo"));

        mockMvc.perform(get("/api/products/category/foo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid product category: foo"));
    }

    @Test
    void createProduct_InvalidNestedImage_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/products/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-123","brand":"Loreal","name":"Cream","price":1.00,"availableStock":1,
                                 "category":"SKINCARE","status":"IN_STOCK","images":[{"imageUrl":"","type":"jpg"}]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
