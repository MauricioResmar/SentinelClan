
package com.robrun.sentinel.vision;

import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Detecta visualmente el indicador de conflicto por negocios.
 *
 * La detección utiliza:
 * 1. Segmentación del color fucsia mediante HSV.
 * 2. Detección de contornos.
 * 3. Validación geométrica del candidato.
 * 4. Validación de píxeles coincidentes.
 * 5. Guardado de evidencias visuales.
 */
public class BusinessConflictDetector {

    private static final Scalar LOWER_PINK =
            new Scalar(165, 100, 120);

    private static final Scalar UPPER_PINK =
            new Scalar(179, 255, 255);

    private static final Scalar LOWER_PINK_RED =
            new Scalar(0, 100, 120);

    private static final Scalar UPPER_PINK_RED =
            new Scalar(5, 255, 255);

    private static final double MIN_AREA = 250;
    private static final double MAX_AREA = 15000;

    // Dimensiones provisionales calibradas con la captura real.
    private static final int MIN_WIDTH = 70;
    private static final int MAX_WIDTH = 120;

    private static final int MIN_HEIGHT = 15;
    private static final int MAX_HEIGHT = 45;

    private static final double MIN_ASPECT_RATIO = 2.0;
    private static final double MAX_ASPECT_RATIO = 5.5;

    private static final int MIN_MATCHING_PIXELS = 150;

    private static final Path DIAGNOSTIC_DIRECTORY =
            Path.of("captures", "business-conflict-diagnostics");

    /**
     * Analiza una captura completa del juego.
     */
    public BusinessConflictDetectionResult analyze(
            BufferedImage image
    ) {

        if (image == null) {
            throw new NullPointerException(
                    "La imagen no puede ser null."
            );
        }

        Mat source = toMat(image);
        Mat hsv = new Mat();
        Mat maskPink = new Mat();
        Mat maskRed = new Mat();
        Mat mask = new Mat();
        Mat hierarchy = new Mat();
        Mat contourInput = new Mat();

        List<MatOfPoint> contours = new ArrayList<>();

        try {

            // Conversión de BGR a HSV.
            Imgproc.cvtColor(
                    source,
                    hsv,
                    Imgproc.COLOR_BGR2HSV
            );

            // Detección del rango principal fucsia.
            Core.inRange(
                    hsv,
                    LOWER_PINK,
                    UPPER_PINK,
                    maskPink
            );

            // Rango adicional para posibles variaciones.
            Core.inRange(
                    hsv,
                    LOWER_PINK_RED,
                    UPPER_PINK_RED,
                    maskRed
            );

            // Combinación de máscaras.
            Core.bitwise_or(
                    maskPink,
                    maskRed,
                    mask
            );

            // findContours modifica la imagen de entrada.
            contourInput = mask.clone();

            Imgproc.findContours(
                    contourInput,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
            );

            Rect bestBounds = null;
            double bestArea = 0;

            // Selección del mejor candidato geométrico.
            for (MatOfPoint contour : contours) {

                double area = Imgproc.contourArea(contour);

                if (area < MIN_AREA || area > MAX_AREA) {
                    continue;
                }

                Rect bounds = Imgproc.boundingRect(contour);

                if (!isValidGeometry(bounds)) {
                    continue;
                }

                if (area > bestArea) {
                    bestArea = area;
                    bestBounds = bounds;
                }
            }

            // No se encontró candidato válido.
            if (bestBounds == null) {

                return new BusinessConflictDetectionResult(
                        false,
                        0,
                        null
                );
            }

            // Contar los píxeles coincidentes dentro del candidato.
            Mat candidateMask = mask.submat(bestBounds);

            int matchingPixels;

            try {

                matchingPixels = Core.countNonZero(
                        candidateMask
                );

            } finally {

                candidateMask.release();
            }

            boolean detected =
                    matchingPixels >= MIN_MATCHING_PIXELS;

            if (detected) {

                saveDiagnostics(
                        source,
                        mask,
                        bestBounds,
                        matchingPixels
                );
            }

            /*
             * Conversión explícita:
             * OpenCV Rect -> java.awt.Rectangle.
             *
             * BusinessConflictDetectionResult utiliza
             * java.awt.Rectangle.
             */
            java.awt.Rectangle resultBounds =
                    new java.awt.Rectangle(
                            bestBounds.x,
                            bestBounds.y,
                            bestBounds.width,
                            bestBounds.height
                    );

            return new BusinessConflictDetectionResult(
                    detected,
                    matchingPixels,
                    resultBounds
            );

        } finally {

            source.release();
            hsv.release();
            maskPink.release();
            maskRed.release();
            mask.release();
            hierarchy.release();
            contourInput.release();

            for (MatOfPoint contour : contours) {
                contour.release();
            }
        }
    }

    /**
     * Valida dimensiones y proporciones del candidato.
     */
    private boolean isValidGeometry(Rect bounds) {

        if (bounds == null) {
            return false;
        }

        if (bounds.width < MIN_WIDTH
                || bounds.width > MAX_WIDTH) {
            return false;
        }

        if (bounds.height < MIN_HEIGHT
                || bounds.height > MAX_HEIGHT) {
            return false;
        }

        double aspectRatio =
                (double) bounds.width / bounds.height;

        return aspectRatio >= MIN_ASPECT_RATIO
                && aspectRatio <= MAX_ASPECT_RATIO;
    }

    /**
     * Guarda las evidencias visuales del detector.
     */
    private void saveDiagnostics(
            Mat original,
            Mat mask,
            Rect bounds,
            int matchingPixels
    ) {

        Mat candidate = original.clone();

        try {

            Files.createDirectories(
                    DIAGNOSTIC_DIRECTORY
            );

            Path originalPath =
                    DIAGNOSTIC_DIRECTORY.resolve(
                            "business-conflict-original.png"
                    );

            Path maskPath =
                    DIAGNOSTIC_DIRECTORY.resolve(
                            "business-conflict-mask.png"
                    );

            Path candidatePath =
                    DIAGNOSTIC_DIRECTORY.resolve(
                            "business-conflict-candidate.png"
                    );

            Imgproc.rectangle(
                    candidate,
                    new Point(bounds.x, bounds.y),
                    new Point(
                            bounds.x + bounds.width,
                            bounds.y + bounds.height
                    ),
                    new Scalar(0, 255, 0),
                    2
            );

            boolean originalSaved =
                    Imgcodecs.imwrite(
                            originalPath.toString(),
                            original
                    );

            boolean maskSaved =
                    Imgcodecs.imwrite(
                            maskPath.toString(),
                            mask
                    );

            boolean candidateSaved =
                    Imgcodecs.imwrite(
                            candidatePath.toString(),
                            candidate
                    );

            String information =
                    "BUSINESS CONFLICT DIAGNOSTIC\n"
                            + "Detected: true\n"
                            + "X: " + bounds.x + "\n"
                            + "Y: " + bounds.y + "\n"
                            + "Width: " + bounds.width + "\n"
                            + "Height: " + bounds.height + "\n"
                            + "Aspect ratio: "
                            + String.format(
                            Locale.ROOT,
                            "%.2f",
                            (double) bounds.width / bounds.height
                    ) + "\n"
                            + "Matching pixels: " + matchingPixels + "\n"
                            + "Original saved: " + originalSaved + "\n"
                            + "Mask saved: " + maskSaved + "\n"
                            + "Candidate saved: " + candidateSaved + "\n";

            Files.writeString(
                    DIAGNOSTIC_DIRECTORY.resolve(
                            "business-conflict-info.txt"
                    ),
                    information
            );

            System.out.println(
                    "Diagnóstico de conflicto guardado en: "
                            + DIAGNOSTIC_DIRECTORY.toAbsolutePath()
            );

        } catch (IOException exception) {

            System.err.println(
                    "No fue posible guardar el diagnóstico: "
                            + exception.getMessage()
            );

        } finally {

            candidate.release();
        }
    }

    /**
     * Convierte BufferedImage a Mat BGR de OpenCV.
     */
    private Mat toMat(BufferedImage image) {

        int width = image.getWidth();
        int height = image.getHeight();

        Mat mat = new Mat(
                height,
                width,
                CvType.CV_8UC3
        );

        byte[] data = new byte[width * height * 3];

        int index = 0;

        for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {

                int rgb = image.getRGB(x, y);

                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                // OpenCV utiliza BGR.
                data[index++] = (byte) blue;
                data[index++] = (byte) green;
                data[index++] = (byte) red;
            }
        }

        mat.put(0, 0, data);

        return mat;
    }
}
