package com.example.facilities.workorder.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.facilities.workorder.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
        "facilities.demo-data=false",
        "facilities.limits.creates-per-client=2",
        "facilities.limits.create-window=1m"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WorkOrderCreateRateLimitApiTest {

    private static final Instant START = Instant.parse("2026-03-02T09:00:00Z");

    @TestConfiguration
    static class AdvancingClock {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(START);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MutableClock clock;

    @Test
    void aClientOverItsCreateLimitGets429WithRetryAfter() throws Exception {
        mvc.perform(create("198.51.100.7")).andExpect(status().isCreated());
        clock.advance(Duration.ofSeconds(20));
        mvc.perform(create("198.51.100.7")).andExpect(status().isCreated());

        mvc.perform(create("198.51.100.7"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "40"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.title").value("Too many requests"));

        mvc.perform(get("/api/work-orders")).andExpect(status().isOk());
        mvc.perform(get("/api/work-orders/summary")).andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void otherClientsAreNotLimitedAndTheLimitResetsAfterTheWindow() throws Exception {
        mvc.perform(create("198.51.100.7")).andExpect(status().isCreated());
        mvc.perform(create("198.51.100.7")).andExpect(status().isCreated());
        mvc.perform(create("198.51.100.7")).andExpect(status().isTooManyRequests());

        mvc.perform(create("198.51.100.8")).andExpect(status().isCreated());

        clock.advance(Duration.ofMinutes(1));
        mvc.perform(create("198.51.100.7")).andExpect(status().isCreated());
    }

    @Test
    void ipv6AddressesInTheSameSlash64ShareALimit() throws Exception {
        mvc.perform(create("2001:db8:1:2::1")).andExpect(status().isCreated());
        mvc.perform(create("2001:db8:1:2::ffff")).andExpect(status().isCreated());
        mvc.perform(create("2001:db8:1:2:abcd::9")).andExpect(status().isTooManyRequests());

        mvc.perform(create("2001:db8:1:3::1")).andExpect(status().isCreated());
    }


    private static MockHttpServletRequestBuilder create(String remoteAddress) {
        return post("/api/work-orders")
                .with(request -> {
                    request.setRemoteAddr(remoteAddress);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Rate-limited order","location":"Tower A","category":"GENERAL",
                         "priority":"LOW","requester":"Morgan Ellis"}
                        """);
    }
}
