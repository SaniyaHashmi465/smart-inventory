package com.example.inventory;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import com.jayway.jsonpath.JsonPath;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
    "app.jwt-secret=test-secret-that-is-at-least-32-characters",
    "app.admin-email=boss@example.com",
    "app.admin-password=BossPass123",
    "spring.datasource.password=unused"})
class SaleFlowTest {
    @Container @ServiceConnection
    static MySQLContainer db = new MySQLContainer("mysql:8.4");

    @Autowired MockMvc mvc;
    String token;

    @Test
    void sellsTheLastItemOnlyOnce() throws Exception {
        String login = send("/api/auth/login",
            "{\"email\":\"boss@example.com\",\"password\":\"BossPass123\"}").getContentAsString();
        token = JsonPath.read(login, "$.accessToken");

        Number category = id(send("/api/categories", "{\"name\":\"Stationery\"}"));
        Number product = id(send("/api/products",
            "{\"sku\":\"PN-001\",\"name\":\"Pen\",\"categoryId\":" + category
                + ",\"price\":10,\"reorderLevel\":1}"));
        send("/api/stock/batches",
            "{\"productId\":" + product + ",\"batchNumber\":\"S001\",\"quantity\":1}");

        String sale = "{\"customer\":\"Buyer\",\"items\":[{\"productId\":" + product
            + ",\"quantity\":1}]}";
        var start = new CountDownLatch(1);
        Callable<MockHttpServletResponse> buyer = () -> {
            start.await();
            return send("/api/sales", sale);
        };

        MockHttpServletResponse first;
        MockHttpServletResponse second;
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(buyer);
            var b = pool.submit(buyer);
            start.countDown();
            first = a.get(30, TimeUnit.SECONDS);
            second = b.get(30, TimeUnit.SECONDS);
        }

        assertEquals(201 + 409, first.getStatus() + second.getStatus());
        expectStock(0);

        Number order = id(first.getStatus() == 201 ? first : second);
        String cancel = "/api/sales/" + order + "/cancel";
        assertEquals(200, send(cancel, "").getStatus());
        assertEquals(409, send(cancel, "").getStatus());
        expectStock(1);
    }

    private MockHttpServletResponse send(String url, String body) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) request.header("Authorization", "Bearer " + token);
        return mvc.perform(request).andReturn().getResponse();
    }

    private Number id(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(response.getContentAsString(), "$.id");
    }

    private void expectStock(int quantity) throws Exception {
        mvc.perform(get("/api/stock/batches").header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$[0].quantity").value(quantity));
    }
}