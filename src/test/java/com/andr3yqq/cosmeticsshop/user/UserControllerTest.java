package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.test.context.ActiveProfiles;

@WebMvcTest(
    controllers = UserController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
    }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(CurrentUserService.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    private UserDTO userDTO;
    private User user;
    private Role role;

    @BeforeEach
    void setUp() {
        role = new Role(1L, "ROLE_USER", LocalDateTime.now(), LocalDateTime.now());
        
        userDTO = new UserDTO();
        userDTO.setId(1L);
        userDTO.setEmail("test@example.com");
        userDTO.setFirstName("John");
        userDTO.setLastName("Doe");
        userDTO.setPhoneNumber("123456789");
        userDTO.setRole("ROLE_USER");
        userDTO.setActive(true);

        user = new User("test@example.com", "John", "Doe");
        user.setId(1L);
        user.setPhoneNumber("123456789");
        user.setRole(role);
        user.setActive(true);

        // Stub getUserById for default BOLA security context checks in tests
        when(userService.getUserById(1L)).thenReturn(user);
        when(userService.getOrCreateUserFromJwt(any())).thenReturn(user);

        // Mock security context for a standard ROLE_USER named test@example.com
        Authentication authentication =
                mock(Authentication.class);
        SecurityContext securityContext =
                mock(SecurityContext.class);
        Jwt jwtMock = mock(Jwt.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn("test@example.com");
        when(authentication.getPrincipal()).thenReturn(jwtMock);
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .when(authentication).getAuthorities();
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void getMe_Success() throws Exception {
        when(userService.getOrCreateUserFromJwt(any())).thenReturn(user);

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.message").value("User profile retrieved successfully"));
    }

    @Test
    void updateUser_Success() throws Exception {
        when(userService.updateUser(any(UserDTO.class))).thenReturn(user);

        mockMvc.perform(put("/api/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User updated successfully"));
    }

    @Test
    void updateUser_NotFound() throws Exception {
        when(userService.updateUser(any(UserDTO.class))).thenThrow(new NotFoundException("User not found"));

        mockMvc.perform(put("/api/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(containsString("User not found")));
    }

    @Test
    void getUserById_Success() throws Exception {
        when(userService.getUserById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void getUserById_NotFound() throws Exception {
        when(userService.getUserById(1L)).thenThrow(new NotFoundException("User not found"));

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("User not found"));
    }

    @Test
    void getUserByEmail_Success() throws Exception {
        when(userService.getUserByEmail("test@example.com")).thenReturn(user);

        mockMvc.perform(get("/api/users/email/test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void getUserByEmail_NotFound() throws Exception {
        when(userService.getUserByEmail("test@example.com")).thenThrow(new NotFoundException("User not found"));

        mockMvc.perform(get("/api/users/email/test@example.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(containsString("User not found")));
    }

    @Test
    void getAllUsers_Success() throws Exception {
        Authentication authentication =
                mock(Authentication.class);
        SecurityContext securityContext =
                mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .when(authentication).getAuthorities();
        SecurityContextHolder.setContext(securityContext);

        try {
            when(userService.getAllUsers(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(user)));

            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].email").value("test@example.com"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }



    @Test
    void getUserRole_Success() throws Exception {
        when(userService.getUserRole(1L)).thenReturn(role);

        mockMvc.perform(get("/api/users/1/role"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ROLE_USER"));
    }

    @Test
    void getUserRole_NotFound() throws Exception {
        when(userService.getUserRole(1L)).thenThrow(new NotFoundException("User not found"));

        mockMvc.perform(get("/api/users/1/role"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUser_Success() throws Exception {
        doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted successfully."));
    }

    @Test
    void getMe_UnexpectedError_ReturnsProblemDetailWithoutExceptionMessage() throws Exception {
        when(userService.getOrCreateUserFromJwt(any())).thenThrow(new RuntimeException("secret db details"));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void getUserById_OtherUser_ReturnsForbiddenProblemDetail() throws Exception {
        User other = new User("other@example.com", "Jane", "Doe");
        other.setId(2L);
        when(userService.getUserById(2L)).thenReturn(other);
        when(userService.getOrCreateUserFromJwt(any())).thenReturn(user);

        mockMvc.perform(get("/api/users/2"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void updateUser_MalformedJson_ReturnsBadRequestProblemDetail() throws Exception {
        mockMvc.perform(put("/api/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
