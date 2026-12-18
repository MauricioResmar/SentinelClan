
package com.robrun.sentinel.vision;

import com.robrun.sentinel.domain.GameAlert;
import com.robrun.sentinel.service.AlertDeduplicationService;
import com.robrun.sentinel.service.AlertNotificationService;
import com.robrun.sentinel.service.AlertProcessingService;
import com.robrun.sentinel.storage.StorageConfig;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AlertDiagnosticService implements AutoCloseable {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private static final Duration BUSINESS_CONFLICT_DEDUPLICATION_WINDOW =
            Duration.ofMinutes(10);

    private final AlertDetector detector;
    private final AlertMaskVisualizer maskVisualizer;
    private final AlertCandidateVisualizer candidateVisualizer;
    private final ChatRegionExtractor regionExtractor;
    private final StorageConfig storageConfig;
    private final Clock clock;

    private final AlertProcessingService alertProcessingService;
    private final AlertDeduplicationService deduplicationService;
    private final AlertNotificationService alertNotificationService;

    // Detector independiente de conflictos por negocios.
    private final BusinessConflictDetector businessConflictDetector;

    // Control de duplicados de conflictos por negocios.
    private Instant lastBusinessConflictNotification;

    /**
     * Constructor por defecto.
     * Mantiene el comportamiento DEBUG durante el desarrollo.
     */
    public AlertDiagnosticService() {
        this(StorageConfig.debugDefaults());
    }

    /**
     * Constructor que permite seleccionar el modo de almacenamiento.
     */
    public AlertDiagnosticService(StorageConfig storageConfig) {
        this(
                new AlertDetector(),
                new AlertMaskVisualizer(),
                new AlertCandidateVisualizer(),
                new ChatRegionExtractor(RobRunVisionConfig.CHAT_REGION),
                Clock.systemDefaultZone(),
                new AlertProcessingService(),
                new AlertDeduplicationService(),
                new AlertNotificationService(),
                storageConfig
        );
    }

    /**
     * Constructor compatible con la versión anterior.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            Path outputDirectory,
            Clock clock
    ) {
        this(
                detector,
                maskVisualizer,
                candidateVisualizer,
                new ChatRegionExtractor(RobRunVisionConfig.CHAT_REGION),
                clock,
                new AlertProcessingService(),
                new AlertDeduplicationService(),
                new AlertNotificationService(),
                debugConfig(outputDirectory)
        );
    }

    /**
     * Constructor compatible con la versión anterior.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            ChatRegionExtractor regionExtractor,
            Path outputDirectory,
            Clock clock
    ) {
        this(
                detector,
                maskVisualizer,
                candidateVisualizer,
                regionExtractor,
                clock,
                new AlertProcessingService(),
                new AlertDeduplicationService(),
                new AlertNotificationService(),
                debugConfig(outputDirectory)
        );
    }

    /**
     * Constructor con inyección del servicio de procesamiento.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            ChatRegionExtractor regionExtractor,
            Path outputDirectory,
            Clock clock,
            AlertProcessingService alertProcessingService
    ) {
        this(
                detector,
                maskVisualizer,
                candidateVisualizer,
                regionExtractor,
                clock,
                alertProcessingService,
                new AlertDeduplicationService(),
                new AlertNotificationService(),
                debugConfig(outputDirectory)
        );
    }

    /**
     * Constructor con inyección del procesamiento y deduplicación.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            ChatRegionExtractor regionExtractor,
            Path outputDirectory,
            Clock clock,
            AlertProcessingService alertProcessingService,
            AlertDeduplicationService deduplicationService
    ) {
        this(
                detector,
                maskVisualizer,
                candidateVisualizer,
                regionExtractor,
                clock,
                alertProcessingService,
                deduplicationService,
                new AlertNotificationService(),
                debugConfig(outputDirectory)
        );
    }

    /**
     * Constructor completo compatible con la versión anterior.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            ChatRegionExtractor regionExtractor,
            Path outputDirectory,
            Clock clock,
            AlertProcessingService alertProcessingService,
            AlertDeduplicationService deduplicationService,
            AlertNotificationService alertNotificationService
    ) {
        this(
                detector,
                maskVisualizer,
                candidateVisualizer,
                regionExtractor,
                clock,
                alertProcessingService,
                deduplicationService,
                alertNotificationService,
                debugConfig(outputDirectory)
        );
    }

    /**
     * Constructor completo con configuración de almacenamiento.
     */
    public AlertDiagnosticService(
            AlertDetector detector,
            AlertMaskVisualizer maskVisualizer,
            AlertCandidateVisualizer candidateVisualizer,
            ChatRegionExtractor regionExtractor,
            Clock clock,
            AlertProcessingService alertProcessingService,
            AlertDeduplicationService deduplicationService,
            AlertNotificationService alertNotificationService,
            StorageConfig storageConfig
    ) {
        this.detector = Objects.requireNonNull(detector);
        this.maskVisualizer = Objects.requireNonNull(maskVisualizer);
        this.candidateVisualizer = Objects.requireNonNull(candidateVisualizer);
        this.regionExtractor = Objects.requireNonNull(regionExtractor);
        this.clock = Objects.requireNonNull(clock);

        this.alertProcessingService =
                Objects.requireNonNull(alertProcessingService);

        this.deduplicationService =
                Objects.requireNonNull(deduplicationService);

        this.alertNotificationService =
                Objects.requireNonNull(alertNotificationService);

        this.businessConflictDetector = new BusinessConflictDetector();

        this.lastBusinessConflictNotification = null;

        this.storageConfig = Objects.requireNonNull(storageConfig);
    }

    /**
     * Ejecuta el diagnóstico visual y el procesamiento OCR.
     */
    public Path analyzeAndSave(BufferedImage original) throws IOException {
        return execute(original).executionDirectory();
    }

    /**
     * Ejecuta el diagnóstico y devuelve solamente alertas nuevas.
     */
    public List<GameAlert> analyzeAndProcess(
            BufferedImage original
    ) throws IOException {
        return execute(original).newAlerts();
    }

    /**
     * Coordina detección de conflictos por negocios,
     * diagnóstico visual, OCR, deduplicación,
     * notificaciones y persistencia selectiva.
     */
    private DiagnosticExecution execute(
            BufferedImage original
    ) throws IOException {

        if (original == null) {
            throw new IllegalArgumentException(
                    "La imagen original no puede ser null"
            );
        }

        // 1. Analizar la captura completa en busca de conflictos por negocios.
        BusinessConflictDetectionResult businessConflictResult =
                businessConflictDetector.analyze(original);

        boolean businessConflictDetected =
                businessConflictResult.detected();

        boolean newBusinessConflict = false;

        if (businessConflictDetected) {

            newBusinessConflict = registerBusinessConflictIfNew();

            System.out.println("-----------------------------------");
            System.out.println("CONFLICTO POR NEGOCIOS DETECTADO");
            System.out.println(
                    "Región: " + businessConflictResult.indicatorBounds()
            );
            System.out.println(
                    "Píxeles coincidentes: "
                            + businessConflictResult.matchingPixels()
            );
            System.out.println(
                    "Conflicto nuevo: " + newBusinessConflict
            );
            System.out.println("-----------------------------------");

            if (newBusinessConflict) {
                try {
                    alertNotificationService.notifyBusinessConflict();

                } catch (RuntimeException notificationException) {

                    System.err.println(
                            "Error al notificar el conflicto por negocios: "
                                    + notificationException.getMessage()
                    );

                    notificationException.printStackTrace();
                }
            }
        }

        // 2. Extraer la región configurada del chat.
        BufferedImage chatRegion = regionExtractor.extract(original);

        // 3. Detectar candidatos mediante OpenCV.
        AlertDetectionResult result = detector.analyze(chatRegion);

        // 4. Ejecutar OCR y parser.
        List<GameAlert> recognizedAlerts =
                alertProcessingService.process(
                        chatRegion,
                        result.candidates()
                );

        // 5. Filtrar alertas duplicadas y notificar las nuevas.
        List<GameAlert> newAlerts = new ArrayList<>();

        for (GameAlert alert : recognizedAlerts) {

            if (deduplicationService.registerIfNew(alert)) {

                newAlerts.add(alert);

                System.out.println("-----------------------------------");
                System.out.println("ALERTA NUEVA DETECTADA");
                System.out.println("Hora: " + alert.detectedAt());
                System.out.println("Usuario: " + alert.userName());
                System.out.println("Ubicación: " + alert.location());
                System.out.println("ID de base: " + alert.baseId());
                System.out.println("-----------------------------------");

                // Enviar alerta inmediata y programar convocatoria.
                try {
                    alertNotificationService.notifyNewAlert(alert);

                } catch (RuntimeException notificationException) {

                    System.err.println(
                            "Error al programar las notificaciones: "
                                    + notificationException.getMessage()
                    );

                    notificationException.printStackTrace();
                }

            } else {

                System.out.println(
                        "ALERTA DUPLICADA DESCARTADA: "
                                + alert.userName()
                                + " #"
                                + alert.baseId()
                );
            }
        }

        // 6. Determinar si debemos guardar evidencias.
        boolean shouldPersist =
                storageConfig.isDebug()
                        || !newAlerts.isEmpty()
                        || newBusinessConflict;

        Path executionDirectory = null;

        if (shouldPersist) {

            executionDirectory = saveEvidence(
                    original,
                    chatRegion,
                    result,
                    newBusinessConflict
            );

            System.out.println(
                    "Evidencias guardadas en: "
                            + executionDirectory.toAbsolutePath()
            );

        } else {

            System.out.println(
                    "Sin evidencias persistidas: "
                            + "modo PRODUCTION y ninguna alerta nueva."
            );
        }

        // 7. Mostrar resumen del diagnóstico.
        System.out.println(
                "Dimensiones del ROI: "
                        + chatRegion.getWidth()
                        + "x"
                        + chatRegion.getHeight()
        );

        System.out.println(
                "Regiones detectadas: "
                        + result.candidates().size()
        );

        System.out.println(
                "Alertas reconocidas: " + recognizedAlerts.size()
        );

        System.out.println(
                "Alertas nuevas: " + newAlerts.size()
        );

        System.out.println(
                "Alertas duplicadas: "
                        + (recognizedAlerts.size() - newAlerts.size())
        );

        System.out.println(
                "Conflicto por negocios detectado: "
                        + businessConflictDetected
        );

        return new DiagnosticExecution(
                executionDirectory,
                newAlerts
        );
    }

    /**
     * Evita notificaciones repetidas de conflictos por negocios
     * durante la ventana de deduplicación.
     */
    private synchronized boolean registerBusinessConflictIfNew() {

        Instant now = Instant.now(clock);

        if (lastBusinessConflictNotification == null
                || Duration.between(
                lastBusinessConflictNotification,
                now
        ).compareTo(
                BUSINESS_CONFLICT_DEDUPLICATION_WINDOW
        ) >= 0) {

            lastBusinessConflictNotification = now;

            return true;
        }

        return false;
    }

    /**
     * Persiste las evidencias de una ejecución.
     */
    private Path saveEvidence(
            BufferedImage original,
            BufferedImage chatRegion,
            AlertDetectionResult result,
            boolean businessConflictDetected
    ) throws IOException {

        String timestamp = LocalDateTime.now(clock).format(FORMATTER);

        Path executionDirectory = storageConfig
                .diagnosticDirectory()
                .resolve(timestamp);

        Files.createDirectories(executionDirectory);

        // En DEBUG conservamos la captura completa.
        // También la conservamos cuando aparece un conflicto nuevo.
        if (storageConfig.isDebug() || businessConflictDetected) {

            ImageIO.write(
                    original,
                    "png",
                    executionDirectory.resolve("original.png").toFile()
            );
        }

        // En ambos modos guardamos la región del chat.
        ImageIO.write(
                chatRegion,
                "png",
                executionDirectory.resolve("chat-region.png").toFile()
        );

        // Guardar máscara binaria de OpenCV.
        maskVisualizer.save(
                result.mask(),
                executionDirectory.resolve("alert-mask.png")
        );

        // Guardar visualización de los candidatos.
        candidateVisualizer.save(
                chatRegion,
                result.candidates(),
                executionDirectory.resolve("alert-detection.png")
        );

        return executionDirectory;
    }

    /**
     * Crea una configuración DEBUG compatible con los
     * constructores anteriores.
     */
    private static StorageConfig debugConfig(Path outputDirectory) {

        Objects.requireNonNull(outputDirectory);

        return new StorageConfig(
                StorageConfig.Mode.DEBUG,
                Path.of("captures"),
                outputDirectory,
                Duration.ofHours(2),
                Duration.ofHours(2),
                Duration.ofMinutes(30),
                200
        );
    }

    /**
     * Cierra los recursos del servicio de notificaciones.
     */
    @Override
    public void close() {
        alertNotificationService.close();
    }

    /**
     * Resultado interno de una ejecución.
     */
    private record DiagnosticExecution(
            Path executionDirectory,
            List<GameAlert> newAlerts
    ) {
        private DiagnosticExecution {
            newAlerts = List.copyOf(newAlerts);
        }
    }
}
