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
import org.springframework.test.web.servlet.ResultActions;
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
class StockFlowTest {
    @Container @ServiceConnection
    static MySQLContainer db = new MySQLContainer("mysql:8.4");

    @Autowired MockMvc mvc;

    @Test
    void keepsStockAndLedgerCorrect() throws Exception {
        String admin = token("/api/auth/login",
            "{\"email\":\"boss@example.com\",\"password\":\"BossPass123\"}");
        String staff = token("/api/auth/register",
            "{\"name\":\"Ravi\",\"email\":\"ravi@example.com\",\"password\":\"password123\"}");

        Number category = id(send("/api/categories", admin, "{\"name\":\"Stationery\"}")
            .andExpect(status().isCreated()));
        Number product = id(send("/api/products", admin,
            "{\"sku\":\"ST-001\",\"name\":\"Notebook\",\"categoryId\":" + category
                + ",\"price\":50,\"reorderLevel\":5}")
            .andExpect(status().isCreated()));

        String opening = "{\"productId\":" + product + ",\"batchNumber\":\"B001\",\"quantity\":10}";
        Number batch = id(send("/api/stock/batches", admin, opening)
            .andExpect(status().isCreated()));
        String adjust = "/api/stock/batches/" + batch + "/adjust";

        send(adjust, admin, "{\"change\":-3,\"reason\":\"Damaged\"}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.quantity").value(7));

        // Rejected requests must not change stock or history
        send(adjust, admin, "{\"change\":-20,\"reason\":\"Test\"}").andExpect(status().isConflict());
        send(adjust, admin, "{\"change\":0,\"reason\":\"Test\"}").andExpect(status().isBadRequest());
        send("/api/stock/batches", admin, opening).andExpect(status().isConflict());
        send(adjust, staff, "{\"change\":1,\"reason\":\"Test\"}").andExpect(status().isForbidden());

        mvc.perform(get("/api/stock/batches").header("Authorization", "Bearer " + staff))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].quantity").value(7));
        mvc.perform(get("/api/stock/movements").header("Authorization", "Bearer " + staff))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].change").value(-3))
            .andExpect(jsonPath("$[1].change").value(10));
    }

    private ResultActions send(String url, String token, String body) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Number id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String token(String url, String body) throws Exception {
        String response = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }
}