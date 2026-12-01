package com.crm.backend.modules.module01_auth_user_management.controller;

import com.crm.backend.modules.module01_auth_user_management.dto.auth.AuthResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.service.AuthService;
import com.crm.backend.security.jwt.JwtService;
import com.crm.backend.security.principal.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void loginReturns200WithTokensWhenValid() throws Exception {
        AuthResponse mockResponse = AuthResponse.builder()
                .accessToken("mock-access")
                .refreshToken("mock-refresh")
                .tokenType("Bearer")
                .expiresInMs(900_000L)
                .user(AuthResponse.AuthUserInfo.builder()
                        .id(1L)
                        .firstName("Super")
                        .lastName("Admin")
                        .fullName("Super Admin")
                        .email("admin@crm.com")
                        .role(RoleName.SUPER_ADMIN)
                        .hierarchyLevel(1)
                        .permissions(List.of("USER_CREATE"))
                        .build())
                .build();

        when(authService.login(any(), any(), any())).thenReturn(mockResponse);

        String payload = """
                {
                  "email": "admin@crm.com",
                  "password": "Password@123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("mock-access"))
                .andExpect(jsonPath("$.data.user.role").value("SUPER_ADMIN"));
    }

    @Test
    void loginReturns400WhenEmailInvalid() throws Exception {
        String invalidPayload = """
                {
                  "email": "not-an-email",
                  "password": ""
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}