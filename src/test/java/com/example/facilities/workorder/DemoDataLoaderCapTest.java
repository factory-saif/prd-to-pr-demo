package com.example.facilities.workorder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"facilities.demo-data=true", "facilities.limits.max-work-orders=3"})
class DemoDataLoaderCapTest {

    @Autowired
    private WorkOrderService service;

    @Test
    void startsWithoutSampleDataWhenTheSamplesDoNotFitUnderTheCap() {
        assertThat(service.storeSize()).isZero();
        assertThat(service.maxWorkOrders()).isEqualTo(3);
    }
}
