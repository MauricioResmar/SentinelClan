
package com.robrun.sentinel.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.LinkOption;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class StorageCleanupServiceTest {

    @TempDir
    Path tempDir;

    private static final Instant NOW =
            Instant.parse("2026-12-17T12:00:00Z");

    private static final Clock FIXED_CLOCK =
            Clock.fixed(NOW, ZoneOffset.UTC);

    private Path captureDirectory() {
        return tempDir.resolve("captures");
    }

    private Path diagnosticDirectory() {
        return captureDirectory().resolve("diagnostics");
    }

    private StorageConfig createConfig(int maxFilesPerCleanup) {
        return new StorageConfig(
                StorageConfig.Mode.DEBUG,
                captureDirectory(),
                diagnosticDirectory(),
                Duration.ofHours(2),
                Duration.ofHours(2),
                Duration.ofMinutes(30),
                maxFilesPerCleanup
        );
    }

    private StorageCleanupService createService(int maxFilesPerCleanup) {
        return new StorageCleanupService(
                createConfig(maxFilesPerCleanup),
                FIXED_CLOCK
        );
    }

    private Path createOldFile(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, "contenido de prueba");

        Files.setLastModifiedTime(
                path,
                FileTime.from(NOW.minus(Duration.ofHours(3)))
        );

        return path;
    }

    private Path createRecentFile(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, "contenido reciente");

        Files.setLastModifiedTime(
                path,
                FileTime.from(NOW.minus(Duration.ofMinutes(30)))
        );

        return path;
    }

    @Test
    void shouldDeleteExpiredCaptureFiles() throws IOException {
        Path expiredCapture = createOldFile(
                captureDirectory().resolve("capture_20261217_100000.png")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertFalse(Files.exists(expiredCapture));
            assertEquals(1, result.scanned());
            assertEquals(1, result.deleted());
            assertEquals(0, result.failed());
        }
    }

    @Test
    void shouldPreserveRecentCaptureFiles() throws IOException {
        Path recentCapture = createRecentFile(
                captureDirectory().resolve("capture_recent.png")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertTrue(Files.exists(recentCapture));
            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
        }
    }

    @Test
    void shouldPreserveExpiredFilesThatDoNotBelongToSentinel()
            throws IOException {

        Path unrelatedPng = createOldFile(
                captureDirectory().resolve("documento.png")
        );

        Path unrelatedText = createOldFile(
                captureDirectory().resolve("notas.txt")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertTrue(Files.exists(unrelatedPng));
            assertTrue(Files.exists(unrelatedText));
            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
        }
    }

    @Test
    void shouldDeleteExpiredDiagnosticFilesRecursively()
            throws IOException {

        Path chatRegion = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("chat-region.png")
        );

        Path alertMask = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("alert-mask.png")
        );

        Path alertDetection = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("alert-detection.png")
        );

        Path original = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("original.png")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertFalse(Files.exists(chatRegion));
            assertFalse(Files.exists(alertMask));
            assertFalse(Files.exists(alertDetection));
            assertFalse(Files.exists(original));

            assertEquals(4, result.scanned());
            assertEquals(4, result.deleted());
            assertEquals(0, result.failed());
        }
    }

    @Test
    void shouldPreserveExpiredDiagnosticFilesNotOwnedBySentinel()
            throws IOException {

        Path unrelatedText = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("notes.txt")
        );

        Path unrelatedImage = createOldFile(
                diagnosticDirectory()
                        .resolve("20261217-100000")
                        .resolve("other-image.png")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertTrue(Files.exists(unrelatedText));
            assertTrue(Files.exists(unrelatedImage));
            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
        }
    }

    @Test
    void shouldPreserveRecentDiagnosticFiles() throws IOException {
        Path recentEvidence = createRecentFile(
                diagnosticDirectory()
                        .resolve("20261217-113000")
                        .resolve("chat-region.png")
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertTrue(Files.exists(recentEvidence));
            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
        }
    }

    @Test
    void shouldRespectMaximumFilesPerCleanup() throws IOException {
        Files.createDirectories(captureDirectory());

        IntStream.range(0, 205).forEach(index -> {
            try {
                createOldFile(
                        captureDirectory().resolve(
                                String.format("capture_%03d.png", index)
                        )
                );
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        });

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertEquals(205, result.scanned());
            assertEquals(200, result.deleted());
            assertEquals(0, result.failed());

            try (var files = Files.list(captureDirectory())) {
                assertEquals(5, files.count());
            }
        }
    }

    @Test
    void shouldDeleteOldestFilesFirst() throws IOException {
        Path oldest = createOldFile(
                captureDirectory().resolve("capture_oldest.png")
        );

        Path newest = createOldFile(
                captureDirectory().resolve("capture_newest.png")
        );

        Files.setLastModifiedTime(
                oldest,
                FileTime.from(NOW.minus(Duration.ofHours(5)))
        );

        Files.setLastModifiedTime(
                newest,
                FileTime.from(NOW.minus(Duration.ofHours(3)))
        );

        try (StorageCleanupService service = createService(1)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertFalse(Files.exists(oldest));
            assertTrue(Files.exists(newest));

            assertEquals(2, result.scanned());
            assertEquals(1, result.deleted());
        }
    }

    @Test
    void shouldHandleNonexistentDirectories() {
        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
            assertEquals(0, result.failed());
            assertEquals(0L, result.bytesFreed());
        }
    }

    @Test
    void shouldCalculateFreedBytesCorrectly() throws IOException {
        Path file = createOldFile(
                captureDirectory().resolve("capture_bytes.png")
        );

        long expectedBytes = Files.size(file);

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertEquals(1, result.deleted());
            assertEquals(expectedBytes, result.bytesFreed());
        }
    }

    @Test
    void shouldNotFollowOrDeleteSymbolicLinks() throws IOException {
        Path externalFile = tempDir.resolve("external.png");
        Files.writeString(externalFile, "archivo externo");

        Path symbolicLink = captureDirectory()
                .resolve("capture_symbolic.png");

        Files.createDirectories(captureDirectory());

        try {
            Files.createSymbolicLink(symbolicLink, externalFile);
        } catch (UnsupportedOperationException | IOException
                 | SecurityException exception) {
            Assumptions.abort(
                    "El sistema no permite crear enlaces simbólicos: "
                            + exception.getMessage()
            );
        }

        Files.setLastModifiedTime(
                symbolicLink,
                FileTime.from(NOW.minus(Duration.ofHours(3)))
        );

        try (StorageCleanupService service = createService(200)) {
            StorageCleanupService.CleanupResult result =
                    service.cleanupNow();

            assertTrue(
                    Files.exists(symbolicLink, LinkOption.NOFOLLOW_LINKS)
            );
            assertTrue(Files.exists(externalFile));
            assertEquals(0, result.scanned());
            assertEquals(0, result.deleted());
        }
    }
}
