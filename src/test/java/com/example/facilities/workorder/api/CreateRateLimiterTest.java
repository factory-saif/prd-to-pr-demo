package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.facilities.workorder.MutableClock;
import com.example.facilities.workorder.WorkOrderLimits;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class CreateRateLimiterTest {

    private static final Instant START = Instant.parse("2026-03-02T09:00:00Z");
    private static final WorkOrderLimits LIMITS = new WorkOrderLimits(5000, 2, Duration.ofMinutes(1));

    private final MutableClock clock = new MutableClock(START);

    @Test
    void refusesNewClientsOnceTheTrackingTableIsFullUntilAWindowExpires() {
        CreateRateLimiter limiter = new CreateRateLimiter(clock, LIMITS, 2);
        limiter.acquire("192.0.2.1");
        clock.advance(Duration.ofSeconds(15));
        limiter.acquire("192.0.2.2");

        assertThatThrownBy(() -> limiter.acquire("192.0.2.3"))
                .isInstanceOfSatisfying(CreateRateLimitExceededException.class,
                        ex -> assertThat(ex.retryAfterSeconds()).isEqualTo(45));
        limiter.acquire("192.0.2.1");
        assertThat(limiter.trackedClients()).isEqualTo(2);

        clock.advance(Duration.ofSeconds(45));
        limiter.acquire("192.0.2.3");
        assertThat(limiter.trackedClients()).isEqualTo(2);
    }

    @Test
    void concurrentNewClientsNeverExceedTheTrackingTableCap() throws Exception {
        int cap = 50;
        CreateRateLimiter limiter = new CreateRateLimiter(clock, LIMITS, cap);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 500; i++) {
                String client = "10.0." + (i / 250) + "." + (i % 250);
                results.add(pool.submit(() -> {
                    go.await();
                    try {
                        limiter.acquire(client);
                        return true;
                    } catch (CreateRateLimitExceededException ex) {
                        return false;
                    }
                }));
            }
            go.countDown();
            long admitted = 0;
            for (Future<Boolean> result : results) {
                admitted += result.get() ? 1 : 0;
            }
            assertThat(admitted).isEqualTo(cap);
            assertThat(limiter.trackedClients()).isEqualTo(cap);
        } finally {
            pool.shutdownNow();
        }
    }
}
