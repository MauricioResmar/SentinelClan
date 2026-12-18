
package com.robrun.sentinel.ocr;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public class TesseractOcrService {

    private static final Path TESSDATA_PATH = Path.of("tessdata");

    private final ITesseract tesseract;
    private final OcrTextCleaner textCleaner;

    public TesseractOcrService() {
        this(6);
    }

    public TesseractOcrService(int pageSegMode) {

        if (pageSegMode < 0 || pageSegMode > 13) {
            throw new IllegalArgumentException(
                    "El modo PSM debe estar entre 0 y 13"
            );
        }

        validateLanguageModel();

        this.tesseract = new Tesseract();
        this.textCleaner = new OcrTextCleaner();

        tesseract.setDatapath(
                TESSDATA_PATH.toAbsolutePath().toString()
        );

        tesseract.setLanguage("spa");
        tesseract.setPageSegMode(pageSegMode);
        tesseract.setOcrEngineMode(1);
    }

    public String extractText(BufferedImage image) {

        Objects.requireNonNull(
                image,
                "La imagen no puede ser null"
        );

        try {
            return tesseract.doOCR(image).trim();

        } catch (TesseractException exception) {

            throw new IllegalStateException(
                    "No fue posible reconocer el texto de la imagen.",
                    exception
            );
        }
    }

    public String extractCleanText(BufferedImage image) {

        String rawText = extractText(image);

        return textCleaner.clean(rawText);
    }

    private void validateLanguageModel() {

        Path languageModel = TESSDATA_PATH.resolve("spa.traineddata");

        if (!Files.exists(languageModel)) {
            throw new IllegalStateException(
                    "No se encontró el modelo español: "
                            + languageModel.toAbsolutePath()
            );
        }
    }
}
