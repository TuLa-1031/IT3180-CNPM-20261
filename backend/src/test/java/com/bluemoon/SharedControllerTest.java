package com.bluemoon;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SharedControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(body).get("token").asText();
    }

    @Test
    void notificationsWithoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminReadsNotifications() throws Exception {
        mockMvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, token("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void residentReadsAndMarksAllNotifications() throws Exception {
        String residentToken = token("cudan");

        mockMvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, residentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(patch("/api/notifications/read-all").header(HttpHeaders.AUTHORIZATION, residentToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void statsOverviewForAdmin() throws Exception {
        mockMvc.perform(get("/api/stats/overview").header(HttpHeaders.AUTHORIZATION, token("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").isNumber())
                .andExpect(jsonPath("$.households").isNumber())
                .andExpect(jsonPath("$.totalDebt").isNumber())
                .andExpect(jsonPath("$.currentMonthPaid").isNumber());
    }

    @Test
    void statsRevenueHasTwelveMonths() throws Exception {
        mockMvc.perform(get("/api/stats/revenue").header(HttpHeaders.AUTHORIZATION, token("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months.length()").value(12));
    }

    @Test
    void statsFeedbackInvalidQuarter_returns400() throws Exception {
        mockMvc.perform(get("/api/stats/feedbacks?quarter=5")
                        .header(HttpHeaders.AUTHORIZATION, token("admin")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void technicianCannotReadStats() throws Exception {
        mockMvc.perform(get("/api/stats/overview").header(HttpHeaders.AUTHORIZATION, token("kythuat")))
                .andExpect(status().isForbidden());
    }

    @Test
    void residentCannotReadHouseholds() throws Exception {
        mockMvc.perform(get("/api/households").header(HttpHeaders.AUTHORIZATION, token("cudan")))
                .andExpect(status().isForbidden());
    }
}
