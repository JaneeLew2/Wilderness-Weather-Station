package com.wilderness.weatherstation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WeatherStationApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
        // Verifies the Spring context starts without errors
    }

    @Test
    void loginWithValidRangerCredentials_returnsToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "username": "ranger01", "password": "forest2025", "role": "RANGER" }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("RANGER"));
    }

    @Test
    void loginWithWrongRole_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "username": "visitor", "password": "explore", "role": "RANGER" }
                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginWithBadPassword_returns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "username": "ranger01", "password": "wrongpassword", "role": "RANGER" }
                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getAllZones_publicEndpoint_returns200() throws Exception {
        mockMvc.perform(get("/api/weather/zones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones").isArray());
    }

    @Test
    void updateThresholds_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/alerts/thresholds")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "heatThresholdF": 90, "coldThresholdF": 35 }
                """))
                .andExpect(status().isUnauthorized());
    }
}
