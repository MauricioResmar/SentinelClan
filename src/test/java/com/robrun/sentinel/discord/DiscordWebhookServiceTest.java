
package com.robrun.sentinel.discord;

import com.robrun.sentinel.domain.GameAlert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class DiscordWebhookServiceTest {

    private DiscordWebhookService discordService;

    private static final String WEBHOOK_URL =
            "https://discord.com/api/webhooks/123456/secret";

    @BeforeEach
    void setUp() {
        discordService = new DiscordWebhookService(WEBHOOK_URL);
    }

    @Test
    void shouldRecognizeConfiguredWebhook() {
        assertTrue(discordService.isConfigured());
    }

    @Test
    void shouldRecognizeMissingWebhook() {

        DiscordWebhookService service =
                new DiscordWebhookService((String) null);

        assertFalse(service.isConfigured());
    }

    @Test
    void shouldFormatAlertMessageCorrectly() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        String message = discordService.formatMessage(alert);

        assertEquals(
                "🚨 **ALERTA DE BASE VULNERADA**\n\n"
                        + "👤 **Usuario:** `Vigo`\n"
                        + "📍 **Ubicación:** `Tierras Altas`\n"
                        + "🆔 **ID de base:** `#40`\n"
                        + "🕒 **Hora del juego:** `23:28`",
                message
        );
    }

    @Test
    void shouldFormatDefenseCallCorrectly() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        String message = discordService.formatDefenseMessage(alert);

        assertEquals(
                "⚔️ **¡LLAMADO A DEFENDER LA BASE!**\n\n"
                        + "🚨 ¡Criminales y policías del clan!\n\n"
                        + "La base del usuario **Vigo**, ubicada en "
                        + "**Tierras Altas**, está en peligro.\n\n"
                        + "¡Polis, guarden la libreta; criminales, "
                        + "suelten el botín: esa base no se va a defender sola!\n\n"
                        + "**¡Que nadie se quede atrás!**\n\n"
                        + "🆔 **ID de base:** `#40`\n"
                        + "🕒 **Hora del juego:** `23:28`",
                message
        );
    }

    @Test
    void shouldBuildValidJsonPayload() {

        GameAlert alert = createAlert("Vigo", "Tierras Altas", 40);

        String payload = discordService.buildPayload(alert);

        assertTrue(payload.startsWith("{"));
        assertTrue(payload.endsWith("}"));

        assertTrue(payload.contains("\"content\":"));
        assertTrue(payload.contains("Vigo"));
        assertTrue(payload.contains("Tierras Altas"));
        assertTrue(payload.contains("#40"));

        assertTrue(
                payload.contains("\"allowed_mentions\":{\"parse\":[]}")
        );
    }

    @Test
    void shouldEscapeSpecialCharactersInJson() {

        GameAlert alert = createAlert(
                "Vig\"o",
                "Zona\nNorte",
                40
        );

        String payload = discordService.buildPayload(alert);

        assertTrue(payload.contains("Vig\\\"o"));
        assertTrue(payload.contains("Zona\\nNorte"));
    }

    @Test
    void shouldRejectInvalidWebhookHost() {

        String invalidUrl =
                "https://example.com/api/webhooks/123456/secret";

        assertThrows(
                IllegalArgumentException.class,
                () -> new DiscordWebhookService(invalidUrl)
        );
    }

    @Test
    void shouldRejectInvalidWebhookPath() {

        String invalidUrl =
                "https://discord.com/channels/123456";

        assertThrows(
                IllegalArgumentException.class,
                () -> new DiscordWebhookService(invalidUrl)
        );
    }

    @Test
    void shouldRejectNonHttpsWebhook() {

        String invalidUrl =
                "http://discord.com/api/webhooks/123456/secret";

        assertThrows(
                IllegalArgumentException.class,
                () -> new DiscordWebhookService(invalidUrl)
        );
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
}
