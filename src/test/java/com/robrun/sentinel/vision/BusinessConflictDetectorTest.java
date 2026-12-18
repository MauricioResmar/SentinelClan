
package com.robrun.sentinel.vision;

import nu.pattern.OpenCV;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class BusinessConflictDetectorTest {

    private final BusinessConflictDetector detector =
            new BusinessConflictDetector();

    @BeforeAll
    static void loadOpenCv() {
        OpenCV.loadLocally();
    }

    @Test
    void shouldNotDetectConflictWithoutPinkColor() {
        BufferedImage image = new BufferedImage(
                400, 200, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, 0, 400, 200);
        graphics.dispose();

        BusinessConflictDetectionResult result =
                detector.analyze(image);

        assertFalse(result.detected());
        assertNull(result.indicatorBounds());
        assertEquals(0, result.matchingPixels());
    }

    @Test
    void shouldDetectHorizontalPinkIndicator() {
        BufferedImage image = new BufferedImage(
                400, 200, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, 0, 400, 200);

        graphics.setColor(new Color(250, 78, 134));
        graphics.fillRect(100, 30, 100, 40);
        graphics.dispose();

        BusinessConflictDetectionResult result =
                detector.analyze(image);

        assertTrue(result.detected());
        assertNotNull(result.indicatorBounds());
        assertTrue(result.matchingPixels() >= 150);
        assertTrue(result.indicatorBounds().width >= 80);
        assertTrue(result.indicatorBounds().height >= 30);
    }

    @Test
    void shouldRejectNullImage() {
        assertThrows(
                NullPointerException.class,
                () -> detector.analyze(null)
        );
    }

    @Test
    void shouldAnalyzeRealBusinessConflictReference()
            throws IOException {

        File referenceFile = new File(
                "captures/references/originalconflict.png"
        );

        assertTrue(
                referenceFile.exists(),
                "No se encontró captures/references/originalconflict.png"
        );

        BufferedImage image = ImageIO.read(referenceFile);

        assertNotNull(
                image,
                "No fue posible cargar la imagen de referencia."
        );

        BusinessConflictDetectionResult result =
                detector.analyze(image);

        System.out.println(
                "\n=== BUSINESS CONFLICT REFERENCE TEST ==="
        );

        System.out.println(
                "Image size: "
                        + image.getWidth()
                        + "x"
                        + image.getHeight()
        );

        System.out.println(
                "Detected: " + result.detected()
        );

        System.out.println(
                "Matching pixels: " + result.matchingPixels()
        );

        System.out.println(
                "Bounds: " + result.indicatorBounds()
        );

        assertNotNull(result);
    }
}
