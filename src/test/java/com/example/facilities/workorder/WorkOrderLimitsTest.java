package com.example.facilities.workorder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class WorkOrderLimitsTest {

    @Configuration
    @EnableConfigurationProperties(WorkOrderLimits.class)
    static class LimitsConfig {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(LimitsConfig.class);

    @Test
    void bindsValidLimits() {
        runner.withPropertyValues(valid())
                .run(context -> assertThat(context.getBean(WorkOrderLimits.class))
                        .isEqualTo(new WorkOrderLimits(3, 2, Duration.ofSeconds(30))));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "facilities.limits.create-window=0s",
            "facilities.limits.create-window=-1m",
            "facilities.limits.max-work-orders=0",
            "facilities.limits.creates-per-client=0"})
    void rejectsNonPositiveLimits(String override) {
        runner.withPropertyValues(valid()).withPropertyValues(override)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void rejectsMissingLimits() {
        runner.run(context -> assertThat(context).hasFailed());
    }

    private static String[] valid() {
        return new String[] {
                "facilities.limits.max-work-orders=3",
                "facilities.limits.creates-per-client=2",
                "facilities.limits.create-window=30s"};
    }
}
