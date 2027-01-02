package com.andr3yqq.cosmeticsshop.image;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.config.SecurityConfig;
import com.andr3yqq.cosmeticsshop.user.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ImageController.class)
@ActiveProfiles("test")
@Import(SecurityConfig.class)
class ImageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ImageService imageService;

    @MockitoBean
    private ImageMapper imageMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private ImageRequest request;
    private ImageResponse response;
    private Image image;

    @BeforeEach
    void setUp() {
        request = new ImageRequest("http://example.com/image.jpg", "product-image", "jpg");
        response = new ImageResponse(1L, "http://example.com/image.jpg", "product-image", "jpg");
        image = new Image(1L, "http://example.com/image.jpg", "product-image", "jpg");
    }

    @Test
    void getAllImages_Success() throws Exception {
        when(imageService.getAllImages(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(image)));
        when(imageMapper.toImageResponse(any(Image.class))).thenReturn(response);

        mockMvc.perform(get("/api/images")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void getImageById_Success() throws Exception {
        when(imageService.getImageById(1L)).thenReturn(image);
        when(imageMapper.toImageResponse(image)).thenReturn(response);

        mockMvc.perform(get("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void getImageById_NotFound_ReturnsNotFound() throws Exception {
        when(imageService.getImageById(1L)).thenThrow(new NotFoundException("Image not found"));

        mockMvc.perform(get("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void createImage_Admin_Success() throws Exception {
        when(imageService.createImage(any(ImageRequest.class))).thenReturn(image);
        when(imageMapper.toImageResponse(image)).thenReturn(response);

        mockMvc.perform(post("/api/images")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void createImage_User_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/images")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateImage_Admin_Success() throws Exception {
        when(imageService.updateImage(eq(1L), any(ImageRequest.class))).thenReturn(image);
        when(imageMapper.toImageResponse(image)).thenReturn(response);

        mockMvc.perform(put("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void updateImage_User_ReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteImage_Admin_Success() throws Exception {
        doNothing().when(imageService).deleteImage(1L);

        mockMvc.perform(delete("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteImage_User_ReturnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/images/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteImage_NotFound_ReturnsNotFound() throws Exception {
        doThrow(new NotFoundException("Image not found with id: 999")).when(imageService).deleteImage(999L);

        mockMvc.perform(delete("/api/images/999")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound());
    }
}
