
package com.robrun.sentinel.capture;

import com.robrun.sentinel.storage.StorageCleanupService;
import com.robrun.sentinel.storage.StorageConfig;
import com.robrun.sentinel.vision.AlertDiagnosticService;

import javax.imageio.ImageIO;
import java.awt.AWTException;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ScreenCaptureService {

    private static final long CAPTURE_INTERVAL_SECONDS = 15;

    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "screen-capture");
                thread.setDaemon(false);
                return thread;
            });

    private final StorageConfig storageConfig;
    private final StorageCleanupService cleanupService;
    private final AlertDiagnosticService diagnosticService;

    private Robot robot;
    private boolean started;
    private boolean stopped;

    /**
     * Constructor por defecto.
     * Durante el desarrollo utiliza DEBUG.
     */
    public ScreenCaptureService() {
        this(StorageConfig.debugDefaults());
    }

    /**
     * Constructor que recibe la configuración de almacenamiento.
     */
    public ScreenCaptureService(StorageConfig storageConfig) {
        this(
                storageConfig,
                new AlertDiagnosticService(storageConfig)
        );
    }

    /**
     * Constructor compatible con la versión anterior.
     */
    public ScreenCaptureService(
            AlertDiagnosticService diagnosticService
    ) {
        this(
                StorageConfig.debugDefaults(),
                diagnosticService
        );
    }

    /**
     * Constructor con inyección de dependencias.
     */
    public ScreenCaptureService(
            StorageConfig storageConfig,
            AlertDiagnosticService diagnosticService
    ) {
        this.storageConfig = Objects.requireNonNull(storageConfig);

        this.diagnosticService = Objects.requireNonNull(
                diagnosticService,
                "El servicio de diagnóstico no puede ser null"
        );

        this.cleanupService = new StorageCleanupService(storageConfig);
    }

    /**
     * Inicia la captura periódica y la limpieza automática.
     */
    public synchronized void start() {

        if (started) {
            throw new IllegalStateException(
                    "El servicio de captura ya está iniciado."
            );
        }

        if (stopped) {
            throw new IllegalStateException(
                    "El servicio de captura ya fue detenido."
            );
        }

        try {
            robot = new Robot();

            // En DEBUG preparamos el directorio de capturas.
            // En PRODUCTION no guardamos capturas completas.
            if (storageConfig.isDebug()) {
                Files.createDirectories(
                        storageConfig.captureDirectory()
                );
            }

            // Iniciar limpieza automática.
            cleanupService.start();

            // Captura inmediata y luego cada 15 segundos.
            scheduler.scheduleAtFixedRate(
                    this::captureSafely,
                    0,
                    CAPTURE_INTERVAL_SECONDS,
                    TimeUnit.SECONDS
            );

            started = true;

            System.out.println(
                    "Servicio de captura iniciado."
            );

            System.out.println(
                    "Intervalo: "
                            + CAPTURE_INTERVAL_SECONDS
                            + " segundos."
            );

            System.out.println(
                    "Modo de almacenamiento: "
                            + storageConfig.mode()
            );

            System.out.println(
                    "Limpieza automática cada "
                            + storageConfig.cleanupInterval().toMinutes()
                            + " minutos."
            );

        } catch (AWTException | IOException | RuntimeException exception) {

            scheduler.shutdownNow();
            cleanupService.close();
            diagnosticService.close();
            stopped = true;

            throw new IllegalStateException(
                    "No fue posible iniciar el servicio de captura.",
                    exception
            );
        }
    }

    /**
     * Captura la pantalla y ejecuta el diagnóstico.
     */
    private void captureSafely() {

        try {
            Rectangle screenBounds = new Rectangle(
                    Toolkit.getDefaultToolkit().getScreenSize()
            );

            BufferedImage image =
                    robot.createScreenCapture(screenBounds);

            // En DEBUG guardamos la captura completa.
            // En PRODUCTION procesamos exclusivamente en memoria.
            if (storageConfig.isDebug()) {

                String filename = "capture_"
                        + LocalDateTime.now().format(FILE_TIMESTAMP)
                        + ".png";

                Path destination = storageConfig
                        .captureDirectory()
                        .resolve(filename);

                boolean saved = ImageIO.write(
                        image,
                        "png",
                        destination.toFile()
                );

                if (!saved) {
                    throw new IOException(
                            "No existe un escritor PNG disponible."
                    );
                }

                System.out.printf(
                        "Captura guardada: %s (%dx%d)%n",
                        destination,
                        image.getWidth(),
                        image.getHeight()
                );

            } else {

                System.out.printf(
                        "Captura procesada en memoria (%dx%d)%n",
                        image.getWidth(),
                        image.getHeight()
                );
            }

            // Ejecutar diagnóstico visual, OCR y notificaciones.
            diagnosticService.analyzeAndSave(image);

        } catch (Exception exception) {

            System.err.println(
                    "Error durante la captura o diagnóstico: "
                            + exception.getMessage()
            );

            exception.printStackTrace();
        }
    }

    /**
     * Detiene los servicios y libera los recursos.
     */
    public synchronized void stop() {

        if (stopped) {
            return;
        }

        stopped = true;

        // 1. Detener capturas periódicas.
        scheduler.shutdownNow();

        // 2. Detener limpieza automática.
        cleanupService.close();

        // 3. Cerrar notificaciones programadas.
        diagnosticService.close();

        System.out.println(
                "Servicio de captura detenido."
        );
    }
}
