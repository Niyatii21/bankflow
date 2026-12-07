package com.bankflow.bankflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "bankflow.security.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void registerIssuesTokenAndProtectedEndpointsRequireIt() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());

        String email = "auth-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"fullName":"Auth Test User","email":"%s","phone":"9876543210","password":"safe-password-123"}
                """.formatted(email);

        String response = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();

        String token = json.readTree(response).get("accessToken").asText();
        mvc.perform(get("/api/customers").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(email));
    }
}
