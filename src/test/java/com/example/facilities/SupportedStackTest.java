package com.example.facilities;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;

class SupportedStackTest {

    // Oldest Spring Boot line that still receives OSS security fixes
    // (https://spring.io/projects/spring-boot#support). Raise it when that line leaves OSS support.
    private static final String SPRING_BOOT_BASELINE = "4.2.0";

    @Test
    void resolvedSpringBootIsAtOrAboveTheSupportedBaseline() {
        String resolved = SpringBootVersion.getVersion();

        assertThat(resolved).as("Spring Boot version on the classpath").isNotNull();
        assertThat(compare(resolved, SPRING_BOOT_BASELINE))
                .as("Spring Boot %s must be at or above the supported baseline %s", resolved, SPRING_BOOT_BASELINE)
                .isGreaterThanOrEqualTo(0);
    }

    private static int compare(String left, String right) {
        int[] a = numericParts(left);
        int[] b = numericParts(right);
        return Arrays.compare(a, b);
    }

    private static int[] numericParts(String version) {
        return Arrays.stream(version.split("[-.]", 4))
                .limit(3)
                .mapToInt(Integer::parseInt)
                .toArray();
    }
}
