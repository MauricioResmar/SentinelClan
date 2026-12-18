
package com.robrun.sentinel.service;

import com.robrun.sentinel.domain.GameAlert;
import com.robrun.sentinel.ocr.ImagePreprocessor;
import com.robrun.sentinel.ocr.TesseractOcrService;
import com.robrun.sentinel.parser.AlertParser;
import com.robrun.sentinel.vision.AlertCandidate;
import com.robrun.sentinel.vision.AlertCandidateExtractor;
import com.robrun.sentinel.vision.AlertDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AlertProcessingServiceTest {

    private AlertProcessingService processingService;

    @BeforeEach
    void setUp() {

        List<String> recognizedTexts = List.of(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                "16:53 El jugador ha iniciado sesión."
        );

        AlertDetector detector = new AlertDetector() {
            @Override
            public List<AlertCandidate> detect(BufferedImage image) {
                return List.of(
                        new AlertCandidate(0, 0, 100, 20),
                        new AlertCandidate(0, 30, 100, 20)
                );
            }
        };

        AlertCandidateExtractor extractor =
                new AlertCandidateExtractor() {
                    @Override
                    public BufferedImage extract(
                            BufferedImage source,
                            AlertCandidate candidate
                    ) {
                        return source;
                    }
                };

        ImagePreprocessor preprocessor =
                new ImagePreprocessor() {
                    @Override
                    public BufferedImage preprocess(BufferedImage source) {
                        return source;
                    }
                };

        AtomicInteger textIndex = new AtomicInteger();

        TesseractOcrService ocrService =
                new TesseractOcrService() {
                    @Override
                    public String extractCleanText(BufferedImage image) {
                        return recognizedTexts.get(
                                textIndex.getAndIncrement()
                        );
                    }
                };

        processingService = new AlertProcessingService(
                detector,
                extractor,
                preprocessor,
                ocrService,
                new AlertParser()
        );
    }

    @Test
    void shouldProcessCandidatesAndReturnValidAlerts() {

        BufferedImage chatRegion = new BufferedImage(
                683,
                499,
                BufferedImage.TYPE_INT_RGB
        );

        List<GameAlert> alerts =
                processingService.process(chatRegion);

        assertEquals(1, alerts.size());

        GameAlert alert = alerts.get(0);

        assertEquals("ema", alert.userName());
        assertEquals("Tierras Altas", alert.location());
        assertEquals(35, alert.baseId());
    }

    @Test
    void shouldRejectNullChatRegion() {

        assertThrows(
                NullPointerException.class,
                () -> processingService.process(null)
        );
    }
}
