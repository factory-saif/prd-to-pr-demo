package com.example.facilities.workorder;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Bounds on what anonymous clients can make the in-memory store hold. The defaults live in
 * {@code application.yml}; a missing or out-of-range value fails startup.
 *
 * @param maxWorkOrders    the most work orders the store keeps; creates above it are rejected with 507
 * @param createsPerClient creates one client may make per {@code createWindow}; more are rejected with 429
 * @param createWindow     the fixed window the per-client create count is measured over
 */
@Validated
@ConfigurationProperties("facilities.limits")
public record WorkOrderLimits(
        @Min(1) int maxWorkOrders,
        @Min(1) int createsPerClient,
        @NotNull @DurationMin(nanos = 1) Duration createWindow) {
}
