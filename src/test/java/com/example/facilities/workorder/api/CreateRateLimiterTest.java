package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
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
    private static final int CAP = CreateRateLimiter.MAX_TRACKED_CLIENTS;

    private final MutableClock clock = new MutableClock(START);
    private final CreateRateLimiter limiter = new CreateRateLimiter(clock, LIMITS);

    @Test
    void refusesNewClientsOnceTheTrackingTableIsFullUntilAWindowExpires() {
        limiter.acquire(client(0));
        clock.advance(Duration.ofSeconds(15));
        for (int i = 1; i < CAP; i++) {
            limiter.acquire(client(i));
        }

        assertThatThrownBy(() -> limiter.acquire("192.0.2.1"))
                .isInstanceOfSatisfying(CreateRateLimitExceededException.class,
                        ex -> assertThat(ex.retryAfterSeconds()).isEqualTo(45));
        assertThatCode(() -> limiter.acquire(client(0))).doesNotThrowAnyException();

        clock.advance(Duration.ofSeconds(45));
        limiter.acquire("192.0.2.1");
        assertThatThrownBy(() -> limiter.acquire("192.0.2.2"))
                .isInstanceOf(CreateRateLimitExceededException.class);
    }

    @Test
    void aBackwardClockStepDoesNotHideAnExpiredSlot() {
        for (int i = 0; i < CAP; i++) {
            limiter.acquire(client(i));
        }
        clock.advance(Duration.ofMinutes(10));
        for (int i = 0; i < CAP - 1; i++) {
            limiter.acquire(client(CAP + i));
        }
        clock.advance(Duration.ofMinutes(-5));
        limiter.acquire("192.0.2.1");
        clock.advance(Duration.ofMinutes(1));

        assertThatCode(() -> limiter.acquire("192.0.2.2")).doesNotThrowAnyException();
    }

    @Test
    void concurrentNewClientsNeverExceedTheTrackingTableCap() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < CAP + 500; i++) {
                String client = client(i);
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
            assertThat(admitted).isEqualTo(CAP);
        } finally {
            pool.shutdownNow();
        }
    }

    private static String client(int n) {
        return "10." + (n / 65536) + "." + (n / 256 % 256) + "." + (n % 256);
    }
}
