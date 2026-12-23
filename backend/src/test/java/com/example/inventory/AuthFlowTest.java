package com.example.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
    "app.jwt-secret=test-secret-that-is-at-least-32-characters",
    "spring.datasource.password=unused"})
class AuthFlowTest {
    @Container @ServiceConnection
    static MySQLContainer db = new MySQLContainer("mysql:8.4");

    @Autowired MockMvc mvc;

    @Test
    void enforcesRolesAndRotatesRefreshToken() throws Exception {
        var result = mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Asha\",\"email\":\"asha@example.com\",\"password\":\"password123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("STAFF"))
            .andReturn();
        String access = com.jayway.jsonpath.JsonPath.read(
            result.getResponse().getContentAsString(), "$.accessToken");
        var cookie = result.getResponse().getCookie("refresh");

        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + access))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
    }
}