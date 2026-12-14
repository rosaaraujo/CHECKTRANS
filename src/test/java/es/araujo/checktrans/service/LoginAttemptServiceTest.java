package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    private final Clock clock = mock(Clock.class);
    private final LoginAttemptService attemptService = new LoginAttemptService(clock);

    @Test
    void shouldLockOnTheFifthFailureForFifteenMinutes() {
        when(clock.instant()).thenReturn(NOW);
        fail(4);
        boolean lockedAfterFour = attemptService.isLocked("ana");

        fail(1);
        boolean lockedAfterFive = attemptService.isLocked("ANA");
        when(clock.instant()).thenReturn(NOW.plusSeconds(15 * 60));

        assertFalse(lockedAfterFour);
        assertTrue(lockedAfterFive);
        assertFalse(attemptService.isLocked("ana"));
    }

    @Test
    void shouldStartAgainAfterTheLockEnds() {
        when(clock.instant()).thenReturn(NOW);
        fail(5);
        when(clock.instant()).thenReturn(NOW.plusSeconds(16 * 60));

        fail(1);

        assertFalse(attemptService.isLocked("ana"));
    }

    @Test
    void shouldForgetFailuresOnReset() {
        when(clock.instant()).thenReturn(NOW);
        fail(4);

        attemptService.reset("ana");
        fail(1);

        assertFalse(attemptService.isLocked("ana"));
    }

    private void fail(int times) {
        for (int i = 0; i < times; i++) {
            attemptService.failed("ana");
        }
    }
}
