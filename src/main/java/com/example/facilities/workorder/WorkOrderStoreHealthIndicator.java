package com.example.facilities.workorder;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Reports OUT_OF_SERVICE (HTTP 503 on /actuator/health) once the store reaches its cap, so an
 * orchestrator can see that the instance can no longer accept work orders.
 */
@Component("workOrderStore")
class WorkOrderStoreHealthIndicator implements HealthIndicator {

    private final WorkOrderService service;

    WorkOrderStoreHealthIndicator(WorkOrderService service) {
        this.service = service;
    }

    @Override
    public Health health() {
        int size = service.storeSize();
        int max = service.maxWorkOrders();
        Health.Builder builder = size >= max ? Health.outOfService() : Health.up();
        return builder.withDetail("workOrders", size).withDetail("maxWorkOrders", max).build();
    }
}
