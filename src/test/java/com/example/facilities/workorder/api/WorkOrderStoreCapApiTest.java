package com.example.facilities.workorder.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {"facilities.demo-data=false", "facilities.limits.max-work-orders=3"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WorkOrderStoreCapApiTest {

    private static final int MAX = 3;

    @Autowired
    private MockMvc mvc;

    @Test
    void createAboveTheCapIsRejectedWith507AndTheListStillWorks() throws Exception {
        for (int i = 1; i <= MAX; i++) {
            mvc.perform(create(i)).andExpect(status().isCreated());
        }

        mvc.perform(create(MAX + 1))
                .andExpect(status().isInsufficientStorage())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(507))
                .andExpect(jsonPath("$.title").value("Work order store full"))
                .andExpect(jsonPath("$.detail").value(
                        "The work-order store is full (3 work orders); no new work orders can be created"));

        mvc.perform(get("/api/work-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(MAX)));
        mvc.perform(get("/api/work-orders/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(MAX));
    }

    @Test
    void healthIsUpBelowTheCapAndOutOfServiceAtIt() throws Exception {
        for (int i = 1; i < MAX; i++) {
            mvc.perform(create(i)).andExpect(status().isCreated());
        }
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mvc.perform(create(MAX)).andExpect(status().isCreated());

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("OUT_OF_SERVICE"));
    }

    // Each create comes from a different client so the per-client rate limit is not what rejects it.
    private static MockHttpServletRequestBuilder create(int n) {
        return post("/api/work-orders")
                .with(request -> {
                    request.setRemoteAddr("203.0.113." + n);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Flood order %d","location":"Tower A","category":"GENERAL",
                         "priority":"LOW","requester":"Morgan Ellis"}
                        """.formatted(n));
    }
}
