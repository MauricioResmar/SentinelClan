
package com.robrun.sentinel.ocr;

import com.robrun.sentinel.vision.ChatRegionExtractor;
import com.robrun.sentinel.vision.RobRunVisionConfig;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TesseractOcrServiceTest {

    @Test
    void shouldRecognizeTextFromChatRegion() throws Exception {

        Path imagePath = Path.of(
                "captures",
                "references",
                "original.png"
        );

        assertTrue(
                Files.exists(imagePath),
                "No se encontró la captura: " + imagePath.toAbsolutePath()
        );

        BufferedImage original = ImageIO.read(imagePath.toFile());

        assertNotNull(original, "No fue posible cargar la captura.");

        ChatRegionExtractor extractor = new ChatRegionExtractor(
                RobRunVisionConfig.CHAT_REGION
        );

        BufferedImage chatRegion = extractor.extract(original);

        TesseractOcrService ocrService = new TesseractOcrService();

        String recognizedText = ocrService.extractText(chatRegion);

        System.out.println("\n===== TEXTO RECONOCIDO DEL CHAT =====");
        System.out.println(recognizedText);
        System.out.println("=====================================");

        assertNotNull(recognizedText);
        assertFalse(
                recognizedText.isBlank(),
                "Tesseract no reconoció texto en la región del chat."
        );
    }
}
