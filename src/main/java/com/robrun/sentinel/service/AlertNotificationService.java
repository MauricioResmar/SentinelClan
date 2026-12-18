
package com.robrun.sentinel.service;

import com.robrun.sentinel.discord.DiscordWebhookService;
import com.robrun.sentinel.domain.GameAlert;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class AlertNotificationService implements AutoCloseable {

    private static final Duration DEFENSE_CALL_DELAY =
            Duration.ofMinutes(3);

    /*
     * Esperas progresivas entre los reintentos.
     *
     * Intento inicial: inmediato.
     * Reintento 1: 5 segundos.
     * Reintento 2: 15 segundos.
     * Reintento 3: 30 segundos.
     */
    private static final List<Duration> RETRY_DELAYS = List.of(
            Duration.ofSeconds(5),
            Duration.ofSeconds(15),
            Duration.ofSeconds(30)
    );

    private final DiscordWebhookService discordWebhookService;
    private final ScheduledExecutorService scheduler;
    private final Duration defenseCallDelay;

    private final AtomicBoolean closed = new AtomicBoolean(false);

    public AlertNotificationService() {
        this(
                new DiscordWebhookService(),
                createScheduler(),
                DEFENSE_CALL_DELAY
        );
    }

    public AlertNotificationService(
            DiscordWebhookService discordWebhookService
    ) {
        this(
                discordWebhookService,
                createScheduler(),
                DEFENSE_CALL_DELAY
        );
    }

    public AlertNotificationService(
            DiscordWebhookService discordWebhookService,
            ScheduledExecutorService scheduler,
            Duration defenseCallDelay
    ) {

        this.discordWebhookService =
                Objects.requireNonNull(discordWebhookService);

        this.scheduler =
                Objects.requireNonNull(scheduler);

        this.defenseCallDelay =
                Objects.requireNonNull(defenseCallDelay);

        if (defenseCallDelay.isNegative()
                || defenseCallDelay.isZero()) {

            throw new IllegalArgumentException(
                    "El tiempo de convocatoria debe ser positivo."
            );
        }
    }

    /**
     * Envía una alerta nueva de base inmediatamente.
     *
     * Después de confirmar el envío, programa
     * la convocatoria de defensa.
     */
    public void notifyNewAlert(GameAlert alert) {

        Objects.requireNonNull(
                alert,
                "La alerta no puede ser null"
        );

        if (closed.get()) {
            throw new IllegalStateException(
                    "El servicio de notificaciones está cerrado."
            );
        }

        System.out.println(
                "[Notifications] Iniciando envío de alerta para: "
                        + alert.userName()
                        + " #"
                        + alert.baseId()
        );

        sendImmediateAlert(alert, 0);
    }

    /**
     * Envía una notificación de conflicto por negocios.
     *
     * No programa convocatoria de defensa.
     */
    public void notifyBusinessConflict() {

        if (closed.get()) {
            throw new IllegalStateException(
                    "El servicio de notificaciones está cerrado."
            );
        }

        System.out.println(
                "[Notifications] Iniciando notificación "
                        + "de conflicto por negocios."
        );

        sendBusinessConflict(0);
    }

    /**
     * Intenta enviar la notificación de negocio.
     */
    private void sendBusinessConflict(int retryIndex) {

        if (closed.get()) {
            return;
        }

        try {

            discordWebhookService.sendBusinessConflict()
                    .whenComplete((result, throwable) -> {

                        if (closed.get()) {
                            return;
                        }

                        if (throwable == null) {

                            System.out.println(
                                    "[Notifications] Conflicto por negocios "
                                            + "notificado correctamente."
                            );

                        } else {

                            onBusinessConflictFailure(
                                    retryIndex,
                                    throwable
                            );
                        }
                    });

        } catch (Exception exception) {

            onBusinessConflictFailure(
                    retryIndex,
                    exception
            );
        }
    }

    /**
     * Gestiona errores y programa los reintentos
     * de la notificación de negocio.
     */
    private void onBusinessConflictFailure(
            int retryIndex,
            Throwable throwable
    ) {

        if (closed.get()) {
            return;
        }

        Throwable cause = unwrapException(throwable);

        if (retryIndex >= RETRY_DELAYS.size()) {

            System.err.println(
                    "[Notifications] No fue posible enviar "
                            + "la notificación de conflicto por negocios "
                            + "después de "
                            + (RETRY_DELAYS.size() + 1)
                            + " intentos."
            );

            logError(cause);
            return;
        }

        Duration retryDelay = RETRY_DELAYS.get(retryIndex);

        int nextAttempt = retryIndex + 2;

        System.err.println(
                "[Notifications] Falló el envío del conflicto por negocios. "
                        + "Reintento "
                        + nextAttempt
                        + " de "
                        + RETRY_DELAYS.size()
                        + " programado en "
                        + retryDelay.toSeconds()
                        + " segundos."
        );

        logError(cause);

        try {

            scheduler.schedule(
                    () -> sendBusinessConflict(retryIndex + 1),
                    retryDelay.toMillis(),
                    TimeUnit.MILLISECONDS
            );

        } catch (RuntimeException schedulingException) {

            System.err.println(
                    "[Notifications] No se pudo programar "
                            + "el reintento del conflicto por negocios: "
                            + schedulingException.getMessage()
            );

            logError(schedulingException);
        }
    }

    /**
     * Intenta enviar la alerta inmediata de una base.
     */
    private void sendImmediateAlert(
            GameAlert alert,
            int retryIndex
    ) {

        if (closed.get()) {
            return;
        }

        try {

            discordWebhookService.send(alert)
                    .whenComplete((result, throwable) -> {

                        if (closed.get()) {
                            return;
                        }

                        if (throwable == null) {

                            onImmediateAlertSuccess(alert);

                        } else {

                            onImmediateAlertFailure(
                                    alert,
                                    retryIndex,
                                    throwable
                            );
                        }
                    });

        } catch (Exception exception) {

            onImmediateAlertFailure(
                    alert,
                    retryIndex,
                    exception
            );
        }
    }

    /**
     * Se ejecuta cuando Discord confirma el envío de una base.
     */
    private void onImmediateAlertSuccess(GameAlert alert) {

        if (closed.get()) {
            return;
        }

        System.out.println(
                "[Notifications] Alerta enviada correctamente a Discord: "
                        + alert.userName()
                        + " #"
                        + alert.baseId()
        );

        scheduleDefenseCall(alert);
    }

    /**
     * Gestiona errores y programa los reintentos de una base.
     */
    private void onImmediateAlertFailure(
            GameAlert alert,
            int retryIndex,
            Throwable throwable
    ) {

        if (closed.get()) {
            return;
        }

        Throwable cause = unwrapException(throwable);

        if (retryIndex >= RETRY_DELAYS.size()) {

            System.err.println(
                    "[Notifications] No fue posible enviar la alerta "
                            + "después de "
                            + (RETRY_DELAYS.size() + 1)
                            + " intentos. Usuario: "
                            + alert.userName()
                            + " #"
                            + alert.baseId()
            );

            logError(cause);
            return;
        }

        Duration retryDelay = RETRY_DELAYS.get(retryIndex);

        int nextAttempt = retryIndex + 2;

        System.err.println(
                "[Notifications] Falló el envío de la alerta. "
                        + "Reintento "
                        + nextAttempt
                        + " de "
                        + RETRY_DELAYS.size()
                        + " programado en "
                        + retryDelay.toSeconds()
                        + " segundos."
        );

        logError(cause);

        try {

            scheduler.schedule(
                    () -> sendImmediateAlert(
                            alert,
                            retryIndex + 1
                    ),
                    retryDelay.toMillis(),
                    TimeUnit.MILLISECONDS
            );

        } catch (RuntimeException schedulingException) {

            System.err.println(
                    "[Notifications] No se pudo programar el reintento: "
                            + schedulingException.getMessage()
            );

            logError(schedulingException);
        }
    }

    /**
     * Programa la convocatoria de defensa después
     * de confirmar el envío de la alerta de base.
     */
    private void scheduleDefenseCall(GameAlert alert) {

        if (closed.get()) {
            return;
        }

        try {

            scheduler.schedule(
                    () -> sendDefenseCallSafely(alert),
                    defenseCallDelay.toMillis(),
                    TimeUnit.MILLISECONDS
            );

            System.out.println(
                    "[Notifications] Convocatoria programada para dentro de "
                            + defenseCallDelay.toMinutes()
                            + " minutos."
            );

        } catch (RuntimeException exception) {

            System.err.println(
                    "[Notifications] No se pudo programar "
                            + "la convocatoria de defensa: "
                            + exception.getMessage()
            );

            logError(exception);
        }
    }

    /**
     * Envía la convocatoria de defensa de una base.
     */
    private void sendDefenseCallSafely(GameAlert alert) {

        if (closed.get()) {
            return;
        }

        try {

            discordWebhookService.sendDefenseCall(alert)
                    .whenComplete((result, throwable) -> {

                        if (throwable == null) {

                            System.out.println(
                                    "[Notifications] Convocatoria enviada "
                                            + "correctamente para: "
                                            + alert.userName()
                                            + " #"
                                            + alert.baseId()
                            );

                        } else {

                            System.err.println(
                                    "[Notifications] Error al enviar "
                                            + "la convocatoria de defensa."
                            );

                            logError(unwrapException(throwable));
                        }
                    });

        } catch (Exception exception) {

            System.err.println(
                    "[Notifications] Error al procesar "
                            + "la convocatoria de defensa."
            );

            logError(exception);
        }
    }

    /**
     * Desenvuelve excepciones asíncronas.
     */
    private Throwable unwrapException(Throwable throwable) {

        Throwable current = throwable;

        while (current.getCause() != null
                && (current instanceof java.util.concurrent.CompletionException
                || current instanceof java.util.concurrent.ExecutionException)) {

            current = current.getCause();
        }

        return current;
    }

    /**
     * Registra información del error.
     */
    private void logError(Throwable throwable) {

        if (throwable != null) {

            System.err.println(
                    "[Notifications] Detalle del error: "
                            + throwable.getMessage()
            );
        }
    }

    /**
     * Crea un ejecutor con un hilo independiente.
     */
    private static ScheduledExecutorService createScheduler() {

        return Executors.newSingleThreadScheduledExecutor(runnable -> {

            Thread thread = new Thread(
                    runnable,
                    "alert-notification-scheduler"
            );

            thread.setDaemon(true);

            return thread;
        });
    }

    /**
     * Detiene las notificaciones programadas y libera recursos.
     */
    @Override
    public void close() {

        if (closed.compareAndSet(false, true)) {

            scheduler.shutdownNow();

            System.out.println(
                    "[Notifications] Servicio de notificaciones detenido."
            );
        }
    }
}
