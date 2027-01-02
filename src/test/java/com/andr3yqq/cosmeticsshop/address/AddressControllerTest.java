package com.andr3yqq.cosmeticsshop.address;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.config.SecurityConfig;
import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AddressController.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, CurrentUserService.class})
class AddressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AddressService addressService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AddressMapper addressMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private AddressRequest request;
    private AddressResponse response;
    private Address address;
    private User user;

    @BeforeEach
    void setUp() {
        request = new AddressRequest("123 Street", "Apt 1", "City", "State", "12345", "Country");
        response = new AddressResponse(1L, "123 Street", "Apt 1", "City", "State", "12345", "Country", Instant.now(), Instant.now());
        address = new Address(1L, "123 Street", "Apt 1", "City", "State", "12345", "Country");

        user = new User("test@example.com", "John", "Doe");
        user.setId(2L);
    }

    @Test
    void getMyAddress_Unauthenticated_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/addresses/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyAddress_Success() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.getAddressForUser(2L)).thenReturn(address);
        when(addressMapper.toAddressResponse(address)).thenReturn(response);

        mockMvc.perform(get("/api/addresses/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void getMyAddress_NoAddress_ReturnsNotFound() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.getAddressForUser(2L)).thenThrow(new NotFoundException("Address not found."));

        mockMvc.perform(get("/api/addresses/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void createMyAddress_Success() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.createAddressForUser(eq(user.getId()), any(AddressRequest.class))).thenReturn(address);
        when(addressMapper.toAddressResponse(address)).thenReturn(response);

        mockMvc.perform(post("/api/addresses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void createMyAddress_InvalidBody_ReturnsBadRequest() throws Exception {
        AddressRequest invalidRequest = new AddressRequest(null, null, null, null, null, null); // blank fields should fail validation
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);

        mockMvc.perform(post("/api/addresses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateMyAddress_Success() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.updateAddressForUser(eq(user.getId()), any(AddressRequest.class))).thenReturn(address);
        when(addressMapper.toAddressResponse(address)).thenReturn(response);

        mockMvc.perform(put("/api/addresses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void deleteMyAddress_Success() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        doNothing().when(addressService).deleteAddressForUser(user.getId());

        mockMvc.perform(delete("/api/addresses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void getAddressById_Owner_Success() throws Exception {
        user.setAddress(address);
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.getAddressById(1L)).thenReturn(address);
        when(addressMapper.toAddressResponse(address)).thenReturn(response);

        mockMvc.perform(get("/api/addresses/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void getAddressById_Admin_Success() throws Exception {
        User adminUser = new User("admin@example.com", "Admin", "User");
        adminUser.setId(3L);

        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(adminUser);
        when(addressService.getAddressById(1L)).thenReturn(address);
        when(addressMapper.toAddressResponse(address)).thenReturn(response);

        mockMvc.perform(get("/api/addresses/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void getAddressById_NonOwnerUser_ReturnsForbidden() throws Exception {
        User otherUser = new User("other@example.com", "Other", "User");
        otherUser.setId(4L);
        otherUser.setAddress(null); // not the owner of address 1

        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(otherUser);
        when(addressService.getAddressById(1L)).thenReturn(address);

        mockMvc.perform(get("/api/addresses/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAddressById_NotFound_ReturnsNotFound() throws Exception {
        when(userService.getOrCreateUserFromJwt(any(Jwt.class))).thenReturn(user);
        when(addressService.getAddressById(999L)).thenThrow(new NotFoundException("Address not found"));

        mockMvc.perform(get("/api/addresses/999")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }
}
