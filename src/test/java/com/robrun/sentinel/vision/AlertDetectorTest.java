
package com.robrun.sentinel.vision;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlertDetectorTest {

    private static AlertDetector detector;

    @BeforeAll
    static void initialize() {
        detector = new AlertDetector();
    }

    @Test
    void shouldDetectHorizontalRedAlert() {

        BufferedImage image = new BufferedImage(
                300, 150, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();

        try {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(0, 0, 300, 150);

            graphics.setColor(Color.RED);
            graphics.fillRect(30, 40, 180, 25);
        } finally {
            graphics.dispose();
        }

        List<AlertCandidate> candidates = detector.detect(image);

        assertFalse(candidates.isEmpty());

        assertTrue(candidates.stream().anyMatch(candidate ->
                candidate.width() >= 170
                        && candidate.height() >= 20
        ));
    }

    @Test
    void shouldReturnEmptyWhenNoRedExists() {

        BufferedImage image = new BufferedImage(
                300, 150, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();

        try {
            graphics.setColor(Color.BLUE);
            graphics.fillRect(0, 0, 300, 150);
        } finally {
            graphics.dispose();
        }

        List<AlertCandidate> candidates = detector.detect(image);

        assertTrue(candidates.isEmpty());
    }
}
