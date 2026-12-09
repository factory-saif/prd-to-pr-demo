package com.example.facilities;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.SpringBootVersion;

class SupportedStackTest {

    // Oldest Spring Boot line that still receives OSS security fixes
    // (https://spring.io/projects/spring-boot#support). Raise it when that line leaves OSS support.
    private static final String SPRING_BOOT_BASELINE = "4.2.0";

    @Test
    void resolvedSpringBootIsAtOrAboveTheSupportedBaseline() {
        String resolved = SpringBootVersion.getVersion();

        assertThat(resolved).as("Spring Boot version on the classpath").isNotNull();
        assertThat(meetsBaseline(resolved))
                .as("Spring Boot %s must be a GA release at or above the supported baseline %s",
                        resolved, SPRING_BOOT_BASELINE)
                .isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "4.2.0, true",
            "4.2.1, true",
            "4.10.0, true",
            "5.0.0, true",
            "4.2.0-RC1, false",
            "4.2.0-SNAPSHOT, false",
            "4.3.0-M1, false",
            "4.1.3, false",
            "3.3.5, false"
    })
    void onlyGaReleasesAtOrAboveTheBaselineQualify(String version, boolean expected) {
        assertThat(meetsBaseline(version)).isEqualTo(expected);
    }

    private static boolean meetsBaseline(String version) {
        // Milestones, release candidates and snapshots predate their GA release, so they never qualify.
        if (!version.matches("\\d+\\.\\d+\\.\\d+")) {
            return false;
        }
        return Arrays.compare(numericParts(version), numericParts(SPRING_BOOT_BASELINE)) >= 0;
    }

    private static int[] numericParts(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }
}
