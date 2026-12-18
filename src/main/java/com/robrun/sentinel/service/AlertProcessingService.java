
package com.robrun.sentinel.service;

import com.robrun.sentinel.domain.GameAlert;
import com.robrun.sentinel.ocr.ImagePreprocessor;
import com.robrun.sentinel.ocr.TesseractOcrService;
import com.robrun.sentinel.parser.AlertParser;
import com.robrun.sentinel.vision.AlertCandidate;
import com.robrun.sentinel.vision.AlertCandidateExtractor;
import com.robrun.sentinel.vision.AlertDetector;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AlertProcessingService {

    private final AlertDetector alertDetector;
    private final AlertCandidateExtractor candidateExtractor;
    private final ImagePreprocessor imagePreprocessor;
    private final TesseractOcrService ocrService;
    private final AlertParser alertParser;

    public AlertProcessingService() {
        this(
                new AlertDetector(),
                new AlertCandidateExtractor(),
                new ImagePreprocessor(),
                new TesseractOcrService(),
                new AlertParser()
        );
    }

    public AlertProcessingService(
            AlertDetector alertDetector,
            AlertCandidateExtractor candidateExtractor,
            ImagePreprocessor imagePreprocessor,
            TesseractOcrService ocrService,
            AlertParser alertParser
    ) {
        this.alertDetector = Objects.requireNonNull(alertDetector);
        this.candidateExtractor = Objects.requireNonNull(candidateExtractor);
        this.imagePreprocessor = Objects.requireNonNull(imagePreprocessor);
        this.ocrService = Objects.requireNonNull(ocrService);
        this.alertParser = Objects.requireNonNull(alertParser);
    }

    /**
     * Detecta candidatos y procesa cada uno mediante OCR y parsing.
     */
    public List<GameAlert> process(BufferedImage chatRegion) {

        Objects.requireNonNull(
                chatRegion,
                "La región del chat no puede ser null"
        );

        List<AlertCandidate> candidates =
                alertDetector.detect(chatRegion);

        return process(chatRegion, candidates);
    }

    /**
     * Procesa candidatos previamente detectados por OpenCV.
     */
    public List<GameAlert> process(
            BufferedImage chatRegion,
            List<AlertCandidate> candidates
    ) {
        Objects.requireNonNull(
                chatRegion,
                "La región del chat no puede ser null"
        );

        Objects.requireNonNull(
                candidates,
                "La lista de candidatos no puede ser null"
        );

        List<GameAlert> detectedAlerts = new ArrayList<>();

        System.out.println();
        System.out.println("====================================");
        System.out.println("INICIANDO PROCESAMIENTO OCR");
        System.out.println("Candidatos recibidos: " + candidates.size());
        System.out.println("====================================");

        int candidateNumber = 0;

        for (AlertCandidate candidate : candidates) {

            candidateNumber++;

            BufferedImage candidateImage =
                    candidateExtractor.extract(chatRegion, candidate);

            BufferedImage processedImage =
                    imagePreprocessor.preprocess(candidateImage);

            String recognizedText =
                    ocrService.extractCleanText(processedImage);

            System.out.println();
            System.out.println("========== OCR CANDIDATO "
                    + candidateNumber + " ==========");

            System.out.println(
                    "Geometría: x=" + candidate.x()
                            + ", y=" + candidate.y()
                            + ", width=" + candidate.width()
                            + ", height=" + candidate.height()
            );

            System.out.println(
                    "Dimensiones del recorte: "
                            + candidateImage.getWidth()
                            + "x"
                            + candidateImage.getHeight()
            );

            System.out.println("Texto OCR limpio:");

            System.out.println(
                    recognizedText.isBlank()
                            ? "[SIN TEXTO RECONOCIDO]"
                            : recognizedText
            );

            Optional<GameAlert> parsedAlert =
                    alertParser.parse(recognizedText);

            if (parsedAlert.isPresent()) {

                GameAlert alert = parsedAlert.get();

                detectedAlerts.add(alert);

                System.out.println();
                System.out.println("RESULTADO: ALERTA RECONOCIDA");
                System.out.println("Hora: " + alert.detectedAt());
                System.out.println("Usuario: " + alert.userName());
                System.out.println("Ubicación: " + alert.location());
                System.out.println("ID de base: " + alert.baseId());

            } else {

                System.out.println();
                System.out.println(
                        "RESULTADO: El texto no corresponde a una alerta válida."
                );
            }

            System.out.println("====================================");
        }

        System.out.println();
        System.out.println("PROCESAMIENTO OCR FINALIZADO");
        System.out.println("Candidatos procesados: " + candidateNumber);
        System.out.println(
                "Alertas válidas reconocidas: " + detectedAlerts.size()
        );
        System.out.println("====================================");

        return List.copyOf(detectedAlerts);
    }
}
