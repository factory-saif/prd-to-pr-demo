package com.example.facilities.workorder;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Bounds on what anonymous clients can make the in-memory store hold.
 *
 * @param maxWorkOrders    the most work orders the store keeps; creates above it are rejected with 507
 * @param createsPerClient creates one client may make per {@code createWindow}; more are rejected with 429
 * @param createWindow     the fixed window the per-client create count is measured over
 */
@Validated
@ConfigurationProperties("facilities.limits")
public record WorkOrderLimits(
        @DefaultValue("5000") @Min(1) int maxWorkOrders,
        @DefaultValue("60") @Min(1) int createsPerClient,
        @DefaultValue("1m") @NotNull Duration createWindow) {

    static final WorkOrderLimits DEFAULTS = new WorkOrderLimits(5000, 60, Duration.ofMinutes(1));
}
