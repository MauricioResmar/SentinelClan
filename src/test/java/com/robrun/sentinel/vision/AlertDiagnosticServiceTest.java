
package com.robrun.sentinel.vision;

import com.robrun.sentinel.storage.StorageConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class AlertDiagnosticServiceTest {

    @TempDir
    Path tempDir;

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-17T12:00:00Z"),
            ZoneId.of("UTC")
    );

    private BufferedImage createTestImage() {
        return new BufferedImage(
                400,
                200,
                BufferedImage.TYPE_INT_RGB
        );
    }

    private StorageConfig createDebugConfig() {
        Path captures = tempDir.resolve("debug-captures");
        Path diagnostics = captures.resolve("diagnostics");

        return new StorageConfig(
                StorageConfig.Mode.DEBUG,
                captures,
                diagnostics,
                Duration.ofHours(2),
                Duration.ofHours(2),
                Duration.ofMinutes(30),
                200
        );
    }

    private StorageConfig createProductionConfig() {
        Path captures = tempDir.resolve("production-captures");
        Path diagnostics = captures.resolve("diagnostics");

        return new StorageConfig(
                StorageConfig.Mode.PRODUCTION,
                captures,
                diagnostics,
                Duration.ofHours(1),
                Duration.ofDays(7),
                Duration.ofMinutes(30),
                200
        );
    }

    @Test
    void shouldGenerateDiagnosticImagesInDebugMode() throws Exception {

        // 1. Crear una imagen artificial para el diagnóstico.
        BufferedImage original = createTestImage();

        // 2. Configurar un directorio temporal para DEBUG.
        Path outputDirectory = tempDir.resolve("debug-diagnostics");

        // 3. Crear el servicio utilizando el constructor compatible.
        try (AlertDiagnosticService service =
                     new AlertDiagnosticService(
                             new AlertDetector(),
                             new AlertMaskVisualizer(),
                             new AlertCandidateVisualizer(),
                             outputDirectory,
                             FIXED_CLOCK
                     )) {

            // 4. Ejecutar el diagnóstico.
            Path resultDirectory = service.analyzeAndSave(original);

            assertNotNull(
                    resultDirectory,
                    "El directorio de diagnóstico no debería ser null en DEBUG."
            );

            // 5. Verificar las cuatro imágenes de evidencia.
            assertTrue(
                    Files.exists(resultDirectory.resolve("original.png")),
                    "No se generó original.png"
            );

            assertTrue(
                    Files.exists(resultDirectory.resolve("chat-region.png")),
                    "No se generó chat-region.png"
            );

            assertTrue(
                    Files.exists(resultDirectory.resolve("alert-mask.png")),
                    "No se generó alert-mask.png"
            );

            assertTrue(
                    Files.exists(resultDirectory.resolve("alert-detection.png")),
                    "No se generó alert-detection.png"
            );

            System.out.println(
                    "Evidencias DEBUG guardadas en: "
                            + resultDirectory.toAbsolutePath()
            );
        }
    }

    @Test
    void shouldNotSaveEvidenceInProductionWhenThereAreNoNewAlerts()
            throws Exception {

        // 1. Crear una imagen sin mensajes de alerta.
        BufferedImage original = createTestImage();

        // 2. Configurar almacenamiento PRODUCTION.
        StorageConfig config = createProductionConfig();

        Path diagnosticDirectory = config.diagnosticDirectory();

        // 3. Crear el servicio con la configuración PRODUCTION.
        try (AlertDiagnosticService service =
                     new AlertDiagnosticService(config)) {

            // 4. Ejecutar el diagnóstico.
            Path resultDirectory = service.analyzeAndSave(original);

            // 5. No debe existir un directorio de evidencias.
            assertNull(
                    resultDirectory,
                    "En PRODUCTION, sin alertas nuevas, el resultado debe ser null."
            );

            assertFalse(
                    Files.exists(diagnosticDirectory),
                    "No debe crearse el directorio de evidencias "
                            + "cuando no existen alertas nuevas."
            );
        }
    }
}
