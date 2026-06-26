package com.example.webhook;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {"server.ssl.enabled=false"}
)
@AutoConfigureMockMvc
class WebhookControllerTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    @Test
    void postWebhookReturns200AndPersists() throws Exception {
        mvc.perform(post("/webhook").content("hello-test").contentType("text/plain"))
           .andExpect(status().isOk());

        Integer count = db.queryForObject(
            "SELECT COUNT(*) FROM webhook_request WHERE body = 'hello-test'", Integer.class);
        assertTrue(count != null && count > 0, "request should be stored in DB");
    }

    @Test
    void listPageRenders() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("list"));
    }
}
