package com.example.facilities.workorder.api;

import com.example.facilities.workorder.WorkOrderLimits;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Fixed-window limit on how many work orders one client may create. */
@Component
class CreateRateLimiter {

    // Bounds the limiter's own memory. Past this many clients in one window, unknown clients
    // are refused rather than tracked, so spraying source addresses cannot exhaust the heap.
    static final int DEFAULT_MAX_TRACKED_CLIENTS = 10_000;

    private record Window(Instant start, int count) {
    }

    // Guarded by this; creates are already serialized by WorkOrderService, so one lock costs nothing.
    private final Map<String, Window> windows = new HashMap<>();
    private final Clock clock;
    private final int limit;
    private final Duration length;
    private final int maxTrackedClients;
    // No tracked window can expire before this, so a full table is not swept again until then.
    private Instant nextSweepAt = Instant.MIN;

    @Autowired
    CreateRateLimiter(Clock clock, WorkOrderLimits limits) {
        this(clock, limits, DEFAULT_MAX_TRACKED_CLIENTS);
    }

    CreateRateLimiter(Clock clock, WorkOrderLimits limits, int maxTrackedClients) {
        this.clock = clock;
        this.limit = limits.createsPerClient();
        this.length = limits.createWindow();
        this.maxTrackedClients = maxTrackedClients;
    }

    /** Counts one create for the client, or throws if it is over its limit for the current window. */
    synchronized void acquire(String remoteAddress) {
        Instant now = clock.instant();
        String client = clientKey(remoteAddress);
        Window current = windows.get(client);
        if (current == null && windows.size() >= maxTrackedClients) {
            sweepExpired(now);
            if (windows.size() >= maxTrackedClients) {
                throw new CreateRateLimitExceededException(Duration.between(now, nextSweepAt));
            }
        }
        Window window = current == null || isExpired(current, now)
                ? new Window(now, 1)
                : new Window(current.start(), Math.min(current.count() + 1, limit + 1));
        windows.put(client, window);
        if (window.count() > limit) {
            throw new CreateRateLimitExceededException(Duration.between(now, window.start().plus(length)));
        }
    }

    synchronized int trackedClients() {
        return windows.size();
    }

    private void sweepExpired(Instant now) {
        if (now.isBefore(nextSweepAt)) {
            return;
        }
        windows.values().removeIf(window -> isExpired(window, now));
        nextSweepAt = windows.values().stream()
                .map(window -> window.start().plus(length))
                .min(Instant::compareTo)
                .orElse(now);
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
