package com.a3soft.backend.controller;

import com.a3soft.backend.service.EmailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void fullAuthProfileAndPasswordResetFlow() throws Exception {
        String email = "flow@example.com";

        String signupJson = """
                {
                  "firstName": "John",
                  "lastName": "Johnson",
                  "mobileNumber": "+91 8899889988",
                  "email": "flow@example.com",
                  "password": "Password@123",
                  "confirmpassword": "Password@123",
                  "addressLineOne": "Flat 101",
                  "addressLineTwo": "MG Road",
                  "city": "Pune",
                  "state": "Maharashtra",
                  "country": "India",
                  "postalCode": "411001"
                }
                """;

        // 1. Signup succeeds
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.email").value(email));

        // 2. Duplicate signup rejected
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson))
                .andExpect(status().isConflict());

        // 3. Unauthenticated profile access rejected
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        // 4. Login issues JWT
        String loginJson = """
                {
                  "email": "flow@example.com",
                  "password": "Password@123"
                }
                """;
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode loginNode = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginNode.get("token").asText();

        // 5. Authenticated profile GET & PUT
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String updateJson = """
                {
                  "firstName": "Johnny",
                  "lastName": "Johnson",
                  "mobileNumber": "+91 9999999999",
                  "addressLineOne": "Flat 202",
                  "addressLineTwo": "FC Road",
                  "city": "Pune",
                  "state": "Maharashtra",
                  "country": "India",
                  "postalCode": "411004"
                }
                """;
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Johnny"))
                .andExpect(jsonPath("$.city").value("Pune"));

        // 6. Forgot password sends OTP via EmailService (mocked in integration test)
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"flow@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtp(eq(email), otpCaptor.capture(), anyInt());
        String capturedOtp = otpCaptor.getValue();

        // 7. Verify OTP returns reset token
        MvcResult verifyResult = mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"flow@example.com\",\"otp\":\"" + capturedOtp + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").isNotEmpty())
                .andReturn();

        String resetToken = objectMapper.readTree(verifyResult.getResponse().getContentAsString())
                .get("resetToken").asText();

        // 8. Reset password succeeds
        String resetJson = """
                {
                  "email": "flow@example.com",
                  "resetToken": "%s",
                  "newPassword": "NewPassword@456",
                  "confirmPassword": "NewPassword@456"
                }
                """.formatted(resetToken);

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 9. Reusing reset token fails
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetJson))
                .andExpect(status().isBadRequest());

        // 10. Old password fails, new password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"flow@example.com\",\"password\":\"NewPassword@456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
