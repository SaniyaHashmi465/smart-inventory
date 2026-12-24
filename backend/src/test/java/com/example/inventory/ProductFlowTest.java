package com.example.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
    "app.jwt-secret=test-secret-that-is-at-least-32-characters",
    "app.admin-email=boss@example.com",
    "app.admin-password=BossPass123",
    "spring.datasource.password=unused"})
class ProductFlowTest {
    @Container @ServiceConnection
    static MySQLContainer db = new MySQLContainer("mysql:8.4");

    @Autowired MockMvc mvc;

    @Test
    void managesProductsAndProtectsData() throws Exception {
        String admin = token("/api/auth/login",
            "{\"email\":\"boss@example.com\",\"password\":\"BossPass123\"}");
        String staff = token("/api/auth/register",
            "{\"name\":\"Ravi\",\"email\":\"ravi@example.com\",\"password\":\"password123\"}");

        mvc.perform(json(post("/api/categories"), staff, "{\"name\":\"Books\"}"))
            .andExpect(status().isForbidden());

        String body = mvc.perform(json(post("/api/categories"), admin, "{\"name\":\"Electronics\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number categoryId = JsonPath.read(body, "$.id");

        String product = "{\"sku\":\"EL-001\",\"name\":\"Wireless Mouse\",\"categoryId\":"
            + categoryId + ",\"price\":599,\"reorderLevel\":10}";

        mvc.perform(json(post("/api/products"), admin, product)).andExpect(status().isCreated());
        mvc.perform(json(post("/api/products"), admin, product)).andExpect(status().isConflict());
        mvc.perform(json(post("/api/products"), admin, product.replace("599", "-5")))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/products").param("q", "mouse")
                .header("Authorization", "Bearer " + staff))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalItems").value(1));

        mvc.perform(delete("/api/categories/" + categoryId)
                .header("Authorization", "Bearer " + admin))
            .andExpect(status().isConflict());
    }

    private String token(String url, String body) throws Exception {
        String response = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token, String body) {
        return request.header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body);
    }
}