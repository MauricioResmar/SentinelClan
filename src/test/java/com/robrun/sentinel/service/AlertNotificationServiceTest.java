
package com.robrun.sentinel.service;

import com.robrun.sentinel.discord.DiscordWebhookService;
import com.robrun.sentinel.domain.GameAlert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AlertNotificationServiceTest {

    private RecordingDiscordWebhookService discordService;
    private CapturedScheduledExecutor scheduler;
    private AlertNotificationService notificationService;

    @BeforeEach
    void setUp() {

        discordService = new RecordingDiscordWebhookService();
        scheduler = new CapturedScheduledExecutor();

        notificationService = new AlertNotificationService(
                discordService,
                scheduler,
                Duration.ofMinutes(3)
        );
    }

    @Test
    void shouldSendImmediateAlertAndScheduleDefenseCall() {

        GameAlert alert = createAlert();

        notificationService.notifyNewAlert(alert);

        // La alerta inmediata debe enviarse.
        assertEquals(1, discordService.alertCalls);
        assertSame(alert, discordService.lastAlert);

        // La convocatoria todavía no debe enviarse.
        assertEquals(0, discordService.defenseCalls);

        // Debe existir una tarea programada.
        assertNotNull(scheduler.scheduledTask);

        // Debe estar programada exactamente a 3 minutos.
        assertEquals(180_000, scheduler.scheduledDelay);
        assertEquals(TimeUnit.MILLISECONDS, scheduler.scheduledUnit);
    }

    @Test
    void shouldSendDefenseCallWhenScheduledTaskExecutes() {

        GameAlert alert = createAlert();

        notificationService.notifyNewAlert(alert);

        assertEquals(0, discordService.defenseCalls);

        // Ejecutamos manualmente la tarea programada.
        scheduler.runScheduledTask();

        assertEquals(1, discordService.defenseCalls);
        assertSame(alert, discordService.lastDefenseAlert);
    }

    @Test
    void shouldRejectNullAlert() {

        assertThrows(
                NullPointerException.class,
                () -> notificationService.notifyNewAlert(null)
        );
    }

    @Test
    void shouldRejectNotificationAfterServiceIsClosed() {

        notificationService.close();

        assertTrue(scheduler.isShutdown());

        assertThrows(
                IllegalStateException.class,
                () -> notificationService.notifyNewAlert(createAlert())
        );
    }

    @Test
    void shouldRejectZeroDefenseCallDelay() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AlertNotificationService(
                        discordService,
                        scheduler,
                        Duration.ZERO
                )
        );
    }

    @Test
    void shouldCloseSchedulerOnlyOnce() {

        notificationService.close();

        assertTrue(scheduler.isShutdown());

        assertDoesNotThrow(notificationService::close);
    }

    private GameAlert createAlert() {

        return new GameAlert(
                LocalTime.of(23, 28),
                "Vigo",
                "Tierras Altas",
                40,
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!"
        );
    }

    /**
     * Discord simulado.
     * No realiza peticiones HTTP.
     */
    private static class RecordingDiscordWebhookService
            extends DiscordWebhookService {

        private int alertCalls;
        private int defenseCalls;

        private GameAlert lastAlert;
        private GameAlert lastDefenseAlert;

        private RecordingDiscordWebhookService() {
            super((String) null);
        }

        @Override
        public CompletableFuture<Void> send(GameAlert alert) {

            alertCalls++;
            lastAlert = alert;

            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> sendDefenseCall(GameAlert alert) {

            defenseCalls++;
            lastDefenseAlert = alert;

            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * Ejecutor controlado que captura la tarea programada
     * para ejecutarla manualmente durante las pruebas.
     */
    private static class CapturedScheduledExecutor
            extends ScheduledThreadPoolExecutor {

        private Runnable scheduledTask;
        private long scheduledDelay;
        private TimeUnit scheduledUnit;

        private CapturedScheduledExecutor() {
            super(1);
        }

        @Override
        public ScheduledFuture<?> schedule(
                Runnable command,
                long delay,
                TimeUnit unit
        ) {

            this.scheduledTask = command;
            this.scheduledDelay = delay;
            this.scheduledUnit = unit;

            return new DummyScheduledFuture();
        }

        private void runScheduledTask() {

            assertNotNull(
                    scheduledTask,
                    "No existe ninguna tarea programada."
            );

            scheduledTask.run();
        }
    }

    /**
     * Resultado ficticio de la tarea programada.
     */
    private static class DummyScheduledFuture
            implements ScheduledFuture<Object> {

        @Override
        public long getDelay(TimeUnit unit) {
            return 0;
        }

        @Override
        public int compareTo(java.util.concurrent.Delayed other) {
            return 0;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            return true;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }

        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public Object get() {
            return null;
        }

        @Override
        public Object get(long timeout, TimeUnit unit) {
            return null;
        }
    }
}
