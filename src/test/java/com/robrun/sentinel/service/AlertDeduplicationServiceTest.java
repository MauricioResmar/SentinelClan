
package com.robrun.sentinel.service;

import com.robrun.sentinel.domain.GameAlert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class AlertDeduplicationServiceTest {

    private AlertDeduplicationService deduplicationService;
    private MutableClock clock;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(
                Instant.parse("2026-12-17T08:00:00Z")
        );

        deduplicationService = new AlertDeduplicationService(
                Duration.ofMinutes(10),
                clock
        );
    }

    @Test
    void shouldRegisterNewAlert() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        assertTrue(
                deduplicationService.registerIfNew(alert)
        );
    }

    @Test
    void shouldRejectDuplicateAlert() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        assertTrue(deduplicationService.registerIfNew(alert));

        assertFalse(deduplicationService.registerIfNew(alert));
    }

    @Test
    void shouldTreatUserNameAndLocationCaseInsensitively() {

        GameAlert firstAlert =
                createAlert("Vigo", "Tierras Altas", 40);

        GameAlert secondAlert =
                createAlert("VIGO", "TIERRAS ALTAS", 40);

        assertTrue(deduplicationService.registerIfNew(firstAlert));

        assertFalse(deduplicationService.registerIfNew(secondAlert));
    }

    @Test
    void shouldRegisterAlertAfterExpirationTime() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        assertTrue(deduplicationService.registerIfNew(alert));

        // Avanzar exactamente diez minutos.
        clock.advance(Duration.ofMinutes(10));

        assertTrue(deduplicationService.registerIfNew(alert));
    }

    @Test
    void shouldRegisterAlertsFromDifferentUsers() {

        GameAlert firstAlert =
                createAlert("Vigo", "Tierras Altas", 40);

        GameAlert secondAlert =
                createAlert("ema", "Tierras Altas", 40);

        assertTrue(deduplicationService.registerIfNew(firstAlert));

        assertTrue(deduplicationService.registerIfNew(secondAlert));
    }

    @Test
    void shouldRegisterAlertAgainAfterClearingRecords() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        assertTrue(deduplicationService.registerIfNew(alert));

        deduplicationService.clear();

        assertTrue(deduplicationService.registerIfNew(alert));
    }

    private GameAlert createAlert(
            String userName,
            String location,
            int baseId
    ) {
        return new GameAlert(
                LocalTime.of(23, 28),
                userName,
                location,
                baseId,
                "23:28 ¡La base de "
                        + userName
                        + " en "
                        + location
                        + " #"
                        + baseId
                        + " está siendo vulnerada!"
        );
    }

    /**
     * Reloj controlable para probar la expiración.
     */
    private static class MutableClock extends Clock {

        private Instant currentInstant;

        private MutableClock(Instant initialInstant) {
            this.currentInstant = initialInstant;
        }

        void advance(Duration duration) {
            currentInstant = currentInstant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}
