
package com.robrun.sentinel.storage;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * Configuración centralizada de almacenamiento de RobRun Sentinel.
 */
public final class StorageConfig {

    public enum Mode {
        DEBUG,
        PRODUCTION
    }

    private final Mode mode;
    private final Path captureDirectory;
    private final Path diagnosticDirectory;
    private final Duration captureRetention;
    private final Duration diagnosticRetention;
    private final Duration cleanupInterval;
    private final int maxFilesPerCleanup;

    public StorageConfig(
            Mode mode,
            Path captureDirectory,
            Path diagnosticDirectory,
            Duration captureRetention,
            Duration diagnosticRetention,
            Duration cleanupInterval,
            int maxFilesPerCleanup
    ) {
        this.mode = Objects.requireNonNull(mode);
        this.captureDirectory = Objects.requireNonNull(captureDirectory);
        this.diagnosticDirectory = Objects.requireNonNull(diagnosticDirectory);
        this.captureRetention = validateDuration(
                captureRetention, "captureRetention"
        );
        this.diagnosticRetention = validateDuration(
                diagnosticRetention, "diagnosticRetention"
        );
        this.cleanupInterval = validateDuration(
                cleanupInterval, "cleanupInterval"
        );

        if (maxFilesPerCleanup <= 0) {
            throw new IllegalArgumentException(
                    "El máximo de archivos por limpieza debe ser positivo."
            );
        }

        this.maxFilesPerCleanup = maxFilesPerCleanup;
    }

    /**
     * Configuración para desarrollo y diagnóstico.
     */
    public static StorageConfig debugDefaults() {
        return new StorageConfig(
                Mode.DEBUG,
                Path.of("captures"),
                Path.of("captures", "diagnostics"),
                Duration.ofHours(2),
                Duration.ofHours(2),
                Duration.ofMinutes(30),
                200
        );
    }

    /**
     * Configuración para ejecución normal.
     */
    public static StorageConfig productionDefaults() {
        return new StorageConfig(
                Mode.PRODUCTION,
                Path.of("captures"),
                Path.of("captures", "diagnostics"),
                Duration.ofHours(1),
                Duration.ofDays(7),
                Duration.ofMinutes(30),
                200
        );
    }

    private static Duration validateDuration(
            Duration duration,
            String name
    ) {
        Objects.requireNonNull(duration, name);

        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(
                    name + " debe ser una duración positiva."
            );
        }

        return duration;
    }

    public Mode mode() {
        return mode;
    }

    public Path captureDirectory() {
        return captureDirectory;
    }

    public Path diagnosticDirectory() {
        return diagnosticDirectory;
    }

    public Duration captureRetention() {
        return captureRetention;
    }

    public Duration diagnosticRetention() {
        return diagnosticRetention;
    }

    public Duration cleanupInterval() {
        return cleanupInterval;
    }

    public int maxFilesPerCleanup() {
        return maxFilesPerCleanup;
    }

    public boolean isDebug() {
        return mode == Mode.DEBUG;
    }

    public boolean isProduction() {
        return mode == Mode.PRODUCTION;
    }
}
