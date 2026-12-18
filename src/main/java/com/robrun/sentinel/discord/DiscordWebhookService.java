
package com.robrun.sentinel.discord;

import com.robrun.sentinel.domain.GameAlert;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class DiscordWebhookService {

    private static final String WEBHOOK_ENVIRONMENT_VARIABLE =
            "ROBRUN_DISCORD_WEBHOOK_URL";

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    private final Optional<URI> webhookUri;
    private final HttpClient httpClient;

    public DiscordWebhookService() {
        this(
                System.getenv(WEBHOOK_ENVIRONMENT_VARIABLE),
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .build()
        );
    }

    public DiscordWebhookService(String webhookUrl) {
        this(webhookUrl, HttpClient.newHttpClient());
    }

    public DiscordWebhookService(
            String webhookUrl,
            HttpClient httpClient
    ) {
        this.webhookUri = parseWebhookUri(webhookUrl);

        this.httpClient = Objects.requireNonNull(
                httpClient,
                "HttpClient no puede ser null"
        );
    }

    public boolean isConfigured() {
        return webhookUri.isPresent();
    }

    /**
     * Envía la notificación inmediata de vulneración de una base.
     */
    public CompletableFuture<Void> send(GameAlert alert) {

        Objects.requireNonNull(
                alert,
                "La alerta no puede ser null"
        );

        return sendMessage(
                formatMessage(alert),
                "Notificación de alerta"
        );
    }

    /**
     * Envía la convocatoria de defensa de una base.
     */
    public CompletableFuture<Void> sendDefenseCall(GameAlert alert) {

        Objects.requireNonNull(
                alert,
                "La alerta no puede ser null"
        );

        return sendMessage(
                formatDefenseMessage(alert),
                "Convocatoria de defensa"
        );
    }

    /**
     * Envía una notificación independiente de conflicto por negocios.
     *
     * No utiliza GameAlert ni programa convocatorias de defensa.
     */
    public CompletableFuture<Void> sendBusinessConflict() {

        return sendMessage(
                formatBusinessConflictMessage(),
                "Conflicto por negocios"
        );
    }

    /**
     * Formato de la notificación inmediata de una base.
     */
    String formatMessage(GameAlert alert) {

        return "🚨 **ALERTA DE BASE VULNERADA**\n\n"
                + "👤 **Usuario:** `"
                + escapeDiscordMarkdown(alert.userName())
                + "`\n"
                + "📍 **Ubicación:** `"
                + escapeDiscordMarkdown(alert.location())
                + "`\n"
                + "🆔 **ID de base:** `#"
                + alert.baseId()
                + "`\n"
                + "🕒 **Hora del juego:** `"
                + alert.detectedAt()
                + "`";
    }

    /**
     * Formato de la convocatoria a defender una base.
     */
    String formatDefenseMessage(GameAlert alert) {

        return "⚔️ **¡LLAMADO A DEFENDER LA BASE!**\n\n"
                + "🚨 ¡Criminales y policías del clan!\n\n"
                + "La base del usuario **"
                + escapeDiscordMarkdown(alert.userName())
                + "**, ubicada en **"
                + escapeDiscordMarkdown(alert.location())
                + "**, está en peligro.\n\n"
                + "¡Polis, guarden la libreta; criminales, suelten el botín: "
                + "esa base no se va a defender sola!\n\n"
                + "**¡Que nadie se quede atrás!**\n\n"
                + "🆔 **ID de base:** `#"
                + alert.baseId()
                + "`\n"
                + "🕒 **Hora del juego:** `"
                + alert.detectedAt()
                + "`";
    }

    /**
     * Mensaje específico para el conflicto por negocios.
     */
    String formatBusinessConflictMessage() {

        return "🚨 **¡CONFLICTO POR NEGOCIOS DETECTADO!** 🚨\n\n"
                + "¡Atención, clan! Parece que los negocios se están poniendo "
                + "interesantes y alguien decidió que la diplomacia estaba "
                + "sobrevalorada. 😂\n\n"
                + "Se convoca a todos los miembros disponibles a participar "
                + "en los duelos y defender los intereses del clan.\n\n"
                + "⚔️ ¡Preparen sus estrategias, afilen su orgullo y no olviden "
                + "que los negocios son negocios… hasta que empiezan los "
                + "disparos!\n\n"
                + "**¡El que no pelea, por lo menos que venga a dar apoyo "
                + "moral!** 🫡";
    }

    /**
     * Construye el JSON de una notificación de base.
     */
    String buildPayload(GameAlert alert) {
        return buildPayload(formatMessage(alert));
    }

    /**
     * Construye el JSON de cualquier mensaje.
     */
    private String buildPayload(String message) {

        return "{"
                + "\"content\":\""
                + escapeJson(message)
                + "\","
                + "\"allowed_mentions\":{\"parse\":[]}"
                + "}";
    }

    /**
     * Ejecuta el envío HTTP asíncrono.
     *
     * El future termina correctamente solamente cuando
     * Discord responde con un código HTTP 2xx.
     */
    private CompletableFuture<Void> sendMessage(
            String message,
            String notificationType
    ) {

        if (webhookUri.isEmpty()) {

            return CompletableFuture.failedFuture(
                    new IllegalStateException(
                            "Webhook de Discord no configurado. "
                                    + notificationType
                                    + " no enviada."
                    )
            );
        }

        HttpRequest request = HttpRequest.newBuilder(
                        webhookUri.get()
                )
                .timeout(REQUEST_TIMEOUT)
                .header(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                )
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                buildPayload(message),
                                StandardCharsets.UTF_8
                        )
                )
                .build();

        return httpClient.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString()
        ).<Void>thenApply(response -> {

            int statusCode = response.statusCode();

            if (statusCode >= 200 && statusCode < 300) {

                System.out.println(
                        "[Discord] "
                                + notificationType
                                + " aceptada correctamente. HTTP "
                                + statusCode
                );

                return null;
            }

            throw new CompletionException(
                    new DiscordWebhookException(
                            notificationType,
                            statusCode,
                            response.body()
                    )
            );

        }).whenComplete((result, exception) -> {

            if (exception != null) {

                Throwable cause = exception;

                while (cause.getCause() != null
                        && (cause instanceof CompletionException
                        || cause instanceof java.util.concurrent.ExecutionException)) {

                    cause = cause.getCause();
                }

                System.err.println(
                        "[Discord] Error al enviar "
                                + notificationType
                                + ": "
                                + cause.getMessage()
                );
            }
        });
    }

    /**
     * Escapa caracteres especiales de Markdown.
     */
    private String escapeDiscordMarkdown(String value) {

        return value
                .replace("\\", "\\\\")
                .replace("`", "\\`");
    }

    /**
     * Escapa caracteres para construir JSON válido.
     */
    private String escapeJson(String value) {

        StringBuilder escaped = new StringBuilder();

        for (char character : value.toCharArray()) {

            switch (character) {

                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");

                default -> {

                    if (character < 0x20) {

                        escaped.append("\\u");

                        escaped.append(
                                String.format("%04x", (int) character)
                        );

                    } else {

                        escaped.append(character);
                    }
                }
            }
        }

        return escaped.toString();
    }

    /**
     * Valida la URL del webhook.
     */
    private Optional<URI> parseWebhookUri(String webhookUrl) {

        if (webhookUrl == null || webhookUrl.isBlank()) {
            return Optional.empty();
        }

        URI uri;

        try {

            uri = URI.create(webhookUrl.trim());

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "La URL del webhook no tiene un formato válido.",
                    exception
            );
        }

        String host = uri.getHost();

        boolean validHost =
                host != null
                        && (
                        host.equalsIgnoreCase("discord.com")
                                || host.equalsIgnoreCase("discordapp.com")
                );

        boolean validPath =
                uri.getPath() != null
                        && uri.getPath().startsWith("/api/webhooks/");

        boolean validScheme =
                "https".equalsIgnoreCase(uri.getScheme());

        if (!validHost || !validPath || !validScheme) {

            throw new IllegalArgumentException(
                    "La URL debe corresponder a un webhook HTTPS de Discord."
            );
        }

        return Optional.of(uri);
    }

    /**
     * Excepción para respuestas HTTP no exitosas de Discord.
     */
    public static class DiscordWebhookException extends RuntimeException {

        private final int statusCode;

        public DiscordWebhookException(
                String notificationType,
                int statusCode,
                String responseBody
        ) {
            super(
                    notificationType
                            + " rechazada por Discord. HTTP "
                            + statusCode
                            + ". Respuesta: "
                            + responseBody
            );

            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
