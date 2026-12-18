
package com.robrun.sentinel.ocr;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImagePreprocessorTest {

    private final ImagePreprocessor preprocessor =
            new ImagePreprocessor();

    @Test
    void shouldPreprocessCandidateAndCompareOcrResults() throws Exception {

        Path inputPath = Path.of(
                "captures",
                "ocr-candidates",
                "candidate-1.png"
        );

        Path outputPath = Path.of(
                "captures",
                "ocr-candidates",
                "candidate-1-preprocessed.png"
        );

        // 1. Leer imagen original.
        BufferedImage original = ImageIO.read(
                inputPath.toFile()
        );

        assertNotNull(
                original,
                "No se pudo cargar la imagen original"
        );

        // 2. Preprocesar imagen.
        BufferedImage processed =
                preprocessor.preprocess(original);

        assertNotNull(
                processed,
                "El preprocesamiento no generó una imagen"
        );

        // 3. Guardar imagen procesada.
        File outputFile = outputPath.toFile();

        assertTrue(
                ImageIO.write(processed, "png", outputFile),
                "No fue posible guardar la imagen procesada"
        );

        // 4. Crear servicio OCR.
        TesseractOcrService ocrService =
                new TesseractOcrService(6);

        // 5. Reconocer texto original.
        String originalText =
                ocrService.extractText(original);

        // 6. Reconocer texto procesado.
        String rawText =
                ocrService.extractText(processed);

        // 7. Obtener texto procesado y limpio.
        String cleanText =
                ocrService.extractCleanText(processed);

        // 8. Mostrar resultados.
        System.out.println("\n========== IMAGEN ORIGINAL ==========");
        System.out.println(originalText);

        System.out.println("\n========== OCR PROCESADO ==========");
        System.out.println(rawText);

        System.out.println("\n========== OCR LIMPIO ==========");
        System.out.println(cleanText);

        System.out.println("\nDimensiones procesadas: "
                + processed.getWidth() + " x "
                + processed.getHeight());

        System.out.println("\nImagen guardada en: "
                + outputFile.getAbsolutePath());

        // 9. Validar dimensiones.
        assertEquals(
                original.getWidth() * 3,
                processed.getWidth()
        );

        assertEquals(
                original.getHeight() * 3,
                processed.getHeight()
        );

        // 10. Validar que la limpieza no devuelva null.
        assertNotNull(cleanText);
    }
}
