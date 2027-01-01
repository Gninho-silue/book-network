package com.example.book_network.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttemptLimiterTest {

    private final Instant start = Instant.parse("2027-01-01T10:00:00Z");
    private final Clock clock = mock(Clock.class);
    private final AttemptLimiter limiter = new AttemptLimiter(clock);

    @Test
    void allowsAttemptsAgainWhenTheWindowIsOver() {
        when(clock.instant()).thenReturn(start);
        for (int i = 0; i < AttemptLimiter.MAX_FAILURES; i++) {
            assertThat(limiter.tryAcquire("a")).isTrue();
        }
        assertThat(limiter.tryAcquire("a")).isFalse();

        when(clock.instant()).thenReturn(start.plus(AttemptLimiter.WINDOW));
        assertThat(limiter.tryAcquire("a")).isTrue();
    }

    @Test
    void successfulAttemptsNeverBlock() {
        when(clock.instant()).thenReturn(start);
        for (int i = 0; i < 5 * AttemptLimiter.MAX_FAILURES; i++) {
            assertThat(limiter.tryAcquire("a")).isTrue();
            limiter.release("a");
        }
    }
}
