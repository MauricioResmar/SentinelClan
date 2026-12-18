
package com.robrun.sentinel.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

public class StorageCleanupService implements AutoCloseable {

    private static final Set<String> DIAGNOSTIC_FILES = Set.of(
            "chat-region.png",
            "alert-mask.png",
            "alert-detection.png",
            "original.png"
    );

    private final StorageConfig config;
    private final Clock clock;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "storage-cleanup");
                thread.setDaemon(true);
                return thread;
            });

    private final AtomicBoolean started = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public StorageCleanupService(StorageConfig config) {
        this(config, Clock.systemUTC());
    }

    public StorageCleanupService(StorageConfig config, Clock clock) {
        this.config = Objects.requireNonNull(config, "config no puede ser null");
        this.clock = Objects.requireNonNull(clock, "clock no puede ser null");
    }

    public void start() {
        if (closed.get()) {
            throw new IllegalStateException(
                    "El servicio de limpieza ya fue cerrado."
            );
        }

        if (!started.compareAndSet(false, true)) {
            return;
        }

        long intervalMillis = config.cleanupInterval().toMillis();

        if (intervalMillis <= 0) {
            started.set(false);
            throw new IllegalArgumentException(
                    "El intervalo de limpieza debe ser de al menos 1 milisegundo."
            );
        }

        scheduler.scheduleWithFixedDelay(
                this::cleanupSafely,
                intervalMillis,
                intervalMillis,
                TimeUnit.MILLISECONDS
        );

        System.out.println(
                "Servicio de limpieza iniciado. Intervalo: "
                        + config.cleanupInterval()
        );
    }

    public CleanupResult cleanupNow() {
        Instant now = clock.instant();

        Instant captureDeadline =
                now.minus(config.captureRetention());

        Instant diagnosticDeadline =
                now.minus(config.diagnosticRetention());

        List<CleanupCandidate> candidates = new ArrayList<>();

        collectDirectFiles(
                config.captureDirectory(),
                captureDeadline,
                candidates
        );

        collectDiagnosticFiles(
                config.diagnosticDirectory(),
                diagnosticDeadline,
                candidates
        );

        candidates.sort(
                Comparator.comparing(CleanupCandidate::modifiedAt)
        );

        int limit = Math.min(
                candidates.size(),
                config.maxFilesPerCleanup()
        );

        int deleted = 0;
        int failed = 0;
        long bytesFreed = 0;

        for (int i = 0; i < limit; i++) {
            CleanupCandidate candidate = candidates.get(i);

            try {
                if (Files.deleteIfExists(candidate.path())) {
                    deleted++;
                    bytesFreed += candidate.size();
                }
            } catch (IOException exception) {
                failed++;
                System.err.println(
                        "No fue posible eliminar "
                                + candidate.path()
                                + ": "
                                + exception.getMessage()
                );
            }
        }

        return new CleanupResult(
                candidates.size(),
                deleted,
                failed,
                bytesFreed
        );
    }

    private void collectDirectFiles(
            Path directory,
            Instant deadline,
            List<CleanupCandidate> candidates
    ) {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }

        try (Stream<Path> files = Files.list(directory)) {
            files.filter(path ->
                            Files.isRegularFile(
                                    path,
                                    LinkOption.NOFOLLOW_LINKS
                            )
                    )
                    .filter(this::isCaptureFile)
                    .forEach(path ->
                            addIfExpired(path, deadline, candidates)
                    );

        } catch (IOException exception) {
            System.err.println(
                    "No fue posible revisar las capturas: "
                            + exception.getMessage()
            );
        }
    }

    private boolean isCaptureFile(Path path) {
        String filename = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return filename.startsWith("capture_")
                && filename.endsWith(".png");
    }

    private void collectDiagnosticFiles(
            Path directory,
            Instant deadline,
            List<CleanupCandidate> candidates
    ) {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }

        try (Stream<Path> files = Files.walk(directory)) {
            files.filter(path ->
                            Files.isRegularFile(
                                    path,
                                    LinkOption.NOFOLLOW_LINKS
                            )
                    )
                    .filter(this::isDiagnosticFile)
                    .forEach(path ->
                            addIfExpired(path, deadline, candidates)
                    );

        } catch (IOException exception) {
            System.err.println(
                    "No fue posible revisar las evidencias: "
                            + exception.getMessage()
            );
        }
    }

    private boolean isDiagnosticFile(Path path) {
        String filename = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return DIAGNOSTIC_FILES.contains(filename);
    }

    private void addIfExpired(
            Path path,
            Instant deadline,
            List<CleanupCandidate> candidates
    ) {
        try {
            if (!Files.isRegularFile(
                    path,
                    LinkOption.NOFOLLOW_LINKS
            )) {
                return;
            }

            FileTime lastModified = Files.getLastModifiedTime(
                    path,
                    LinkOption.NOFOLLOW_LINKS
            );

            Instant modifiedAt = lastModified.toInstant();

            if (modifiedAt.isBefore(deadline)) {
                long size = Files.size(path);

                candidates.add(
                        new CleanupCandidate(path, modifiedAt, size)
                );
            }

        } catch (IOException exception) {
            System.err.println(
                    "No fue posible inspeccionar "
                            + path
                            + ": "
                            + exception.getMessage()
            );
        }
    }

    private void cleanupSafely() {
        try {
            CleanupResult result = cleanupNow();

            if (result.deleted() > 0 || result.failed() > 0) {
                System.out.printf(
                        "Limpieza completada: revisados=%d, eliminados=%d, "
                                + "fallidos=%d, bytes liberados=%d%n",
                        result.scanned(),
                        result.deleted(),
                        result.failed(),
                        result.bytesFreed()
                );
            }

        } catch (Exception exception) {
            System.err.println(
                    "Error durante la limpieza automática: "
                            + exception.getMessage()
            );
            exception.printStackTrace();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        scheduler.shutdownNow();
    }

    private record CleanupCandidate(
            Path path,
            Instant modifiedAt,
            long size
    ) {
    }

    public record CleanupResult(
            int scanned,
            int deleted,
            int failed,
            long bytesFreed
    ) {
    }
}
