
package com.robrun.sentinel.parser;

import com.robrun.sentinel.domain.GameAlert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AlertParserTest {

    private AlertParser alertParser;

    @BeforeEach
    void setUp() {
        alertParser = new AlertParser();
    }

    @Test
    void shouldParseAlertWithHashSymbol() {

        String message =
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!";

        Optional<GameAlert> result = alertParser.parse(message);

        assertTrue(result.isPresent());

        GameAlert alert = result.get();

        assertEquals(LocalTime.of(23, 28), alert.detectedAt());
        assertEquals("Vigo", alert.userName());
        assertEquals("Tierras Altas", alert.location());
        assertEquals(40, alert.baseId());
        assertEquals(message, alert.rawMessage());
    }

    @Test
    void shouldParseOcrAlertWithLeadingNoiseAndTrailingText() {

        String message =
                "23:28 ¡La base de Y Vigo en Tierras Altas #40 está siendo vulnerada! "
                        + "2230 Conflicto para nenocios";

        Optional<GameAlert> result = alertParser.parse(message);

        assertTrue(result.isPresent());

        GameAlert alert = result.get();

        assertEquals(LocalTime.of(23, 28), alert.detectedAt());
        assertEquals("Y Vigo", alert.userName());
        assertEquals("Tierras Altas", alert.location());
        assertEquals(40, alert.baseId());
    }

    @Test
    void shouldParseAlertWithSpaceAfterHashSymbol() {

        String message =
                "10:45 ¡La base de Alpha en Zona Norte # 12 está siendo vulnerada!";

        Optional<GameAlert> result = alertParser.parse(message);

        assertTrue(result.isPresent());

        GameAlert alert = result.get();

        assertEquals(LocalTime.of(10, 45), alert.detectedAt());
        assertEquals("Alpha", alert.userName());
        assertEquals("Zona Norte", alert.location());
        assertEquals(12, alert.baseId());
    }

    @Test
    void shouldAcceptMinimumTwoDigitIdentifier() {

        String message =
                "08:15 ¡La base de Delta en Zona Sur #10 está siendo vulnerada!";

        Optional<GameAlert> result = alertParser.parse(message);

        assertTrue(result.isPresent());
        assertEquals(10, result.get().baseId());
    }

    @Test
    void shouldAcceptMaximumTwoDigitIdentifier() {

        String message =
                "08:15 ¡La base de Delta en Zona Sur #99 está siendo vulnerada!";

        Optional<GameAlert> result = alertParser.parse(message);

        assertTrue(result.isPresent());
        assertEquals(99, result.get().baseId());
    }

    @Test
    void shouldRejectThreeDigitIdentifier() {

        String message =
                "23:28 ¡La base de Vigo en Tierras Altas #135 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldRejectOneDigitIdentifier() {

        String message =
                "23:28 ¡La base de Vigo en Tierras Altas #5 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldRejectIdentifierWithoutHashSymbol() {

        String message =
                "16:52 ¡La base de ema en Tierras Altas 35 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldRejectIdentifierWithDollarSymbol() {

        String message =
                "23:28 ¡La base de Vigo en Tierras Altas $40 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldRejectIdentifierWithPlusSymbol() {

        String message =
                "16:52 ¡La base de ema en Tierras Altas +35 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenMessageIsNull() {
        assertTrue(alertParser.parse(null).isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenMessageIsBlank() {
        assertTrue(alertParser.parse("   ").isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenMessageIsNotAnAlert() {

        String message = "16:52 El jugador ha iniciado sesión.";

        assertTrue(alertParser.parse(message).isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenAlertHasInvalidTime() {

        String message =
                "25:90 ¡La base de Delta en Zona Sur #35 está siendo vulnerada!";

        assertTrue(alertParser.parse(message).isEmpty());
    }
}
