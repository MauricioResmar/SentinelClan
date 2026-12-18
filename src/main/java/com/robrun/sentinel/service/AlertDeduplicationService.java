
package com.robrun.sentinel.service;

import com.robrun.sentinel.domain.GameAlert;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class AlertDeduplicationService {

    private final ConcurrentHashMap<String, Instant> processedAlerts =
            new ConcurrentHashMap<>();

    private final Duration expirationTime;
    private final Clock clock;

    public AlertDeduplicationService() {
        this(Duration.ofMinutes(10), Clock.systemUTC());
    }

    /**
     * Constructor para configurar la expiración y facilitar pruebas.
     */
    public AlertDeduplicationService(
            Duration expirationTime,
            Clock clock
    ) {
        this.expirationTime = Objects.requireNonNull(expirationTime);
        this.clock = Objects.requireNonNull(clock);

        if (expirationTime.isNegative() || expirationTime.isZero()) {
            throw new IllegalArgumentException(
                    "El tiempo de expiración debe ser positivo"
            );
        }
    }

    /**
     * Registra una alerta si no existe una alerta equivalente
     * dentro de la ventana de expiración.
     *
     * @return true si es nueva y puede notificarse.
     */
    public boolean registerIfNew(GameAlert alert) {

        Objects.requireNonNull(
                alert,
                "La alerta no puede ser null"
        );

        Instant now = clock.instant();
        Instant expirationLimit = now.minus(expirationTime);

        // Eliminar registros antiguos.
        processedAlerts.entrySet().removeIf(
                entry -> !entry.getValue().isAfter(expirationLimit)
        );

        String key = buildKey(alert);

        AtomicBoolean isNew = new AtomicBoolean(false);

        processedAlerts.compute(key, (ignored, lastSeen) -> {

            if (lastSeen == null) {
                isNew.set(true);
                return now;
            }

            return lastSeen;
        });

        return isNew.get();
    }

    /**
     * Construye la clave utilizando los datos de la alerta.
     */
    private String buildKey(GameAlert alert) {

        return String.join(
                "|",
                alert.detectedAt().toString(),
                normalize(alert.userName()),
                normalize(alert.location()),
                String.valueOf(alert.baseId())
        );
    }

    private String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Elimina todos los registros de deduplicación.
     */
    public void clear() {
        processedAlerts.clear();
    }
}
