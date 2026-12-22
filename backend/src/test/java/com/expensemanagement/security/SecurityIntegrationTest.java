package com.expensemanagement.security;

import com.expensemanagement.entity.User;
import com.expensemanagement.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Unauthenticated request to protected API returns 401 JSON")
    void unauthenticatedAccess_Returns401() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Public managers endpoint returns active managers without exposing email addresses")
    void publicManagersEndpoint_OmitsEmails() throws Exception {
        mockMvc.perform(get("/api/auth/managers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].fullName").exists())
                .andExpect(jsonPath("$.data[0].email").doesNotExist());
    }

    @Test
    @DisplayName("Public app config endpoint returns branding and currency defaults")
    void publicConfigEndpoint_ReturnsDefaults() throws Exception {
        mockMvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.brandName").exists())
                .andExpect(jsonPath("$.data.defaultCurrency").exists())
                .andExpect(jsonPath("$.data.supportedCurrencies", hasItem("INR")));
    }

    @Test
    @DisplayName("Public registration ignores ADMIN role and assigns ROLE_EMPLOYEE")
    void registerWithAdminRole_AssignsEmployeeOnly() throws Exception {
        String payload = """
                {
                  "firstName": "Security",
                  "lastName": "Tester",
                  "email": "security.tester@company.com",
                  "password": "Password123!",
                  "department": "QA",
                  "role": "ADMIN"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_EMPLOYEE")))
                .andExpect(jsonPath("$.data.roles", not(hasItem("ROLE_ADMIN"))))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.path("data").path("token").asText();
        assertFalse(token.isBlank());

        // Attempt to access admin endpoint with new token -> must be 403 Forbidden
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Deactivating a user immediately invalidates their existing JWT session")
    void deactivatedUser_ExistingJwtRejected() throws Exception {
        String payload = """
                {
                  "firstName": "Temp",
                  "lastName": "Worker",
                  "email": "temp.worker@company.com",
                  "password": "Password123!"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.path("data").path("token").asText();

        // Works while active
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Deactivate account directly in DB
        User user = userRepository.findByEmail("temp.worker@company.com").orElseThrow();
        user.setActive(false);
        userRepository.save(user);

        // Existing token must now be rejected with 401
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
