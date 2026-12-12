package com.ticketflow.customerservice.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("standalone")
@AutoConfigureMockMvc
class MeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void rejectsUnauthenticatedAccess() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void provisionsProfileUpdatesPreferencesAndClosesAccount() throws Exception {
        String sub = UUID.randomUUID().toString();
        String email = sub + "@ticketflow.ma";

        // 1. Auto-provision on first GET /api/v1/me
        mockMvc.perform(get("/api/v1/me")
                        .with(jwt().jwt(j -> j
                                .subject(sub)
                                .claim("email", email)
                                .claim("given_name", "Sara")
                                .claim("family_name", "Idrissi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keycloakSub").value(sub))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.emailEnabled").value(true))
                .andExpect(jsonPath("$.telegramEnabled").value(false))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 2. Update notification preferences
        mockMvc.perform(patch("/api/v1/me/preferences")
                        .with(jwt().jwt(j -> j.subject(sub)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"telegramEnabled":true,"marketingOptOut":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telegramEnabled").value(true))
                .andExpect(jsonPath("$.marketingOptOut").value(true));

        // 3. Close and anonymize account
        mockMvc.perform(delete("/api/v1/me")
                        .with(jwt().jwt(j -> j.subject(sub))))
                .andExpect(status().isNoContent());

        // 4. Subsequent access returns 410 Gone
        mockMvc.perform(get("/api/v1/me")
                        .with(jwt().jwt(j -> j.subject(sub))))
                .andExpect(status().isGone());
    }
}