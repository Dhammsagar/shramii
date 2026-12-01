package com.shramii.controller;

import com.shramii.entity.Role;
import com.shramii.repository.LocationPingRepository;
import com.shramii.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test: full Spring context + security filter chain + H2.
 * Users are created by DataSeeder using the values in src/test/resources/application.yml.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;

    @MockitoBean LocationPingRepository locationPingRepository; // MongoDB is not used in tests

    private String bearer(Long id, String email, Role role) {
        return "Bearer " + jwtService.generateToken(id, email, role);
    }

    @Test
    void loginWithSeededCustomerReturnsJwt() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@shramii.com\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@shramii.com\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCallingAdminApiGets403() throws Exception {
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", bearer(4L, "customer@shramii.com", Role.CUSTOMER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void agentCallingCustomerApiGets403() throws Exception {
        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", bearer(2L, "agent1@shramii.com", Role.AGENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenGets401() throws Exception {
        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidTokenGets401() throws Exception {
        mockMvc.perform(get("/api/admin/orders").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid token"));
    }

    @Test
    void adminCanListOrders() throws Exception {
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", bearer(1L, "admin@shramii.com", Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void invalidSignupReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"bad\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }
}
