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
class PurchaseFlowTest {
    @Container @ServiceConnection
    static MySQLContainer db = new MySQLContainer("mysql:8.4");

    @Autowired MockMvc mvc;

    @Test
    void increasesStockOnlyWhenGoodsAreReceived() throws Exception {
        String admin = token("/api/auth/login",
            "{\"email\":\"boss@example.com\",\"password\":\"BossPass123\"}");

        Number category = read(send("/api/categories", admin, "{\"name\":\"Stationery\"}"), "$.id");
        Number supplier = read(send("/api/suppliers", admin, "{\"name\":\"XYZ Supplies\"}"), "$.id");
        Number product = read(send("/api/products", admin,
            "{\"sku\":\"ST-001\",\"name\":\"Notebook\",\"categoryId\":" + category
                + ",\"price\":50,\"reorderLevel\":5}"), "$.id");

        String created = send("/api/purchases", admin,
            "{\"supplierId\":" + supplier + ",\"items\":[{\"productId\":" + product
                + ",\"quantity\":10,\"unitCost\":40}]}")
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number order = JsonPath.read(created, "$.id");
        Number item = JsonPath.read(created, "$.items[0].id");

        String place = "/api/purchases/" + order + "/order";
        String receive = "/api/purchases/" + order + "/items/" + item + "/receive";

        // A draft cannot be received
        send(receive, admin, delivery(4)).andExpect(status().isConflict());
        send(place, admin, "").andExpect(status().isOk());
        expectCount(admin, "/api/stock/batches", 0);

        send(receive, admin, delivery(4))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PARTIALLY_RECEIVED"));
        send(receive, admin, delivery(7)).andExpect(status().isConflict());
        send(receive, admin, delivery(6))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RECEIVED"));

        mvc.perform(get("/api/stock/batches").header("Authorization", "Bearer " + admin))
            .andExpect(jsonPath("$[0].quantity").value(10));
        expectCount(admin, "/api/stock/movements", 2);
        send("/api/purchases/" + order + "/cancel", admin, "").andExpect(status().isConflict());
    }

    private String delivery(int quantity) {
        return "{\"quantity\":" + quantity + ",\"batchNumber\":\"P001\"}";
    }

    private void expectCount(String token, String url, int count) throws Exception {
        mvc.perform(get(url).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(count));
    }

    private ResultActions send(String url, String token, String body) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Number read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    private String token(String url, String body) throws Exception {
        String response = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }
}