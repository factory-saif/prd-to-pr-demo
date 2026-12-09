package com.example.facilities.workorder.api;

import java.time.Duration;

class CreateRateLimitExceededException extends RuntimeException {

    private final long retryAfterSeconds;

    CreateRateLimitExceededException(Duration retryAfter) {
        super("Too many work orders created from this client; try again later");
        long seconds = retryAfter.toSeconds() + (retryAfter.toNanosPart() > 0 ? 1 : 0);
        this.retryAfterSeconds = Math.max(1, seconds);
    }

    long retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
