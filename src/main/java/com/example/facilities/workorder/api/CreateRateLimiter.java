package com.example.facilities.workorder.api;

import com.example.facilities.workorder.WorkOrderLimits;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Fixed-window limit on how many work orders one client may create. */
@Component
class CreateRateLimiter {

    // Bounds the limiter's own memory. Past this many clients in one window, unknown clients
    // are refused rather than tracked, so spraying source addresses cannot exhaust the heap.
    static final int MAX_TRACKED_CLIENTS = 10_000;

    private record Window(Instant start, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;
    private final int limit;
    private final Duration length;

    CreateRateLimiter(Clock clock, WorkOrderLimits limits) {
        this.clock = clock;
        this.limit = limits.createsPerClient();
        this.length = limits.createWindow();
    }

    /** Counts one create for the client, or throws if it is over its limit for the current window. */
    void acquire(String remoteAddress) {
        Instant now = clock.instant();
        String client = clientKey(remoteAddress);
        if (windows.size() >= MAX_TRACKED_CLIENTS && !windows.containsKey(client)) {
            windows.values().removeIf(window -> isExpired(window, now));
            if (windows.size() >= MAX_TRACKED_CLIENTS) {
                throw new CreateRateLimitExceededException(length);
            }
        }
        Window window = windows.compute(client, (key, current) -> current == null || isExpired(current, now)
                ? new Window(now, 1)
                : new Window(current.start(), Math.min(current.count() + 1, limit + 1)));
        if (window.count() > limit) {
            throw new CreateRateLimitExceededException(Duration.between(now, window.start().plus(length)));
        }
    }

    private boolean isExpired(Window window, Instant now) {
        return !now.isBefore(window.start().plus(length));
    }

    // One IPv6 host usually owns a whole /64, so limit by that prefix instead of the full address.
    static String clientKey(String remoteAddress) {
        if (remoteAddress == null || remoteAddress.indexOf(':') < 0) {
            return String.valueOf(remoteAddress);
        }
        try {
            InetAddress address = InetAddress.getByName(remoteAddress);
            if (address instanceof Inet6Address) {
                byte[] prefix = new byte[8];
                System.arraycopy(address.getAddress(), 0, prefix, 0, 8);
                return HexFormat.of().formatHex(prefix) + "::/64";
            }
            return address.getHostAddress();
        } catch (UnknownHostException ex) {
            return remoteAddress;
        }
    }
}
