package com.bluemoon;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountManagementControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String bearerToken(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(body).get("token").asText();
    }

    private Map<String, Object> residentAccount() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", "taikhoan_kt");
        body.put("password", "123456");
        body.put("fullName", "Tài khoản kiểm thử");
        body.put("email", "taikhoan_kt@example.com");
        body.put("phone", "0900000000");
        body.put("role", "RESIDENT");
        body.put("status", "ACTIVE");
        body.put("residentId", 2);
        return body;
    }

    @Test
    void adminCreatesResidentAccount_linksResident_andThatResidentCanUsePortal() throws Exception {
        String adminToken = bearerToken("admin", "123456");
        String response = mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(residentAccount())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("taikhoan_kt"))
                .andExpect(jsonPath("$.role").value("RESIDENT"))
                .andExpect(jsonPath("$.residentId").value(2))
                .andExpect(content().string(not(containsString("password"))))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(response);
        int createdId = created.get("id").asInt();

        String residentToken = bearerToken("taikhoan_kt", "123456");
        mockMvc.perform(get("/api/households/me").header(HttpHeaders.AUTHORIZATION, residentToken))
                .andExpect(status().isOk());

        Map<String, Object> locked = Map.of("status", "LOCKED");
        mockMvc.perform(patch("/api/users/" + createdId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(locked)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOCKED"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"taikhoan_kt\",\"password\":\"123456\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

        Map<String, Object> unlocked = Map.of("status", "ACTIVE");
        mockMvc.perform(patch("/api/users/" + createdId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unlocked)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void adminCanUpdateAccountAndClearResidentLink() throws Exception {
        String adminToken = bearerToken("admin", "123456");
        Map<String, Object> body = residentAccount();
        body.put("username", "taikhoan_sua");
        body.put("residentId", null);
        body.put("fullName", "Tên sau cập nhật");

        String created = mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = objectMapper.readTree(created).get("id").asInt();

        body.remove("password");
        body.put("status", "LOCKED");
        mockMvc.perform(put("/api/users/" + id)
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Tên sau cập nhật"))
                .andExpect(jsonPath("$.residentId").doesNotExist())
                .andExpect(jsonPath("$.status").value("LOCKED"));
    }

    @Test
    void nonAdminCannotCreateOrChangeUsers() throws Exception {
        String accountantToken = bearerToken("ketoan", "123456");

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, accountantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(residentAccount())))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/users/5/status")
                        .header(HttpHeaders.AUTHORIZATION, accountantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"LOCKED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotCreateDuplicateUsername() throws Exception {
        String adminToken = bearerToken("admin", "123456");
        Map<String, Object> body = residentAccount();
        body.put("username", "admin");

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CODE"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("username"));
    }
}
