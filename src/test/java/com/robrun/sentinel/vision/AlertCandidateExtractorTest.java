
package com.robrun.sentinel.vision;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlertCandidateExtractorTest {

    @Test
    void shouldExtractAndSaveDetectedCandidates() throws Exception {

        // 1. Cargar captura original.
        Path imagePath = Path.of(
                "captures",
                "references",
                "original.png"
        );

        assertTrue(
                Files.exists(imagePath),
                "No se encontró la captura original: "
                        + imagePath.toAbsolutePath()
        );

        BufferedImage original = ImageIO.read(imagePath.toFile());

        assertNotNull(original, "No fue posible cargar la captura.");

        System.out.printf(
                "Captura original: %d x %d px%n",
                original.getWidth(),
                original.getHeight()
        );

        // 2. Extraer región del chat.
        ChatRegionExtractor regionExtractor =
                new ChatRegionExtractor(RobRunVisionConfig.CHAT_REGION);

        BufferedImage chatRegion = regionExtractor.extract(original);

        System.out.printf(
                "Región del chat: %d x %d px%n",
                chatRegion.getWidth(),
                chatRegion.getHeight()
        );

        // 3. Detectar candidatos mediante OpenCV.
        AlertDetector detector = new AlertDetector();

        List<AlertCandidate> candidates = detector.detect(chatRegion);

        assertFalse(
                candidates.isEmpty(),
                "OpenCV no detectó candidatos en el chat."
        );

        System.out.println(
                "Total de candidatos detectados: " + candidates.size()
        );

        // 4. Preparar extractor.
        AlertCandidateExtractor candidateExtractor =
                new AlertCandidateExtractor();

        Path outputDirectory = Path.of(
                "captures",
                "ocr-candidates"
        );

        Files.createDirectories(outputDirectory);

        // 5. Extraer y guardar cada candidato.
        int index = 1;

        for (AlertCandidate candidate : candidates) {

            BufferedImage crop = candidateExtractor.extract(
                    chatRegion,
                    candidate
            );

            Path output = outputDirectory.resolve(
                    "candidate-" + index + ".png"
            );

            ImageIO.write(crop, "png", output.toFile());

            System.out.println("-----------------------------------");
            System.out.println("Candidato: " + index);

            System.out.printf(
                    "Geometría: x=%d, y=%d, width=%d, height=%d%n",
                    candidate.x(),
                    candidate.y(),
                    candidate.width(),
                    candidate.height()
            );

            System.out.printf(
                    "Dimensiones del recorte: %d x %d px%n",
                    crop.getWidth(),
                    crop.getHeight()
            );

            System.out.println(
                    "Imagen guardada: " + output.toAbsolutePath()
            );

            index++;
        }

        System.out.println("-----------------------------------");
        System.out.println("Extracción de candidatos finalizada.");
    }
}
