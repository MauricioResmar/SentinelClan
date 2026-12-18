
package com.robrun.sentinel.vision;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class ChatRegionExtractorTest {

    @Test
    void shouldExtractRegionUsingImageProportions() {

        BufferedImage source = new BufferedImage(
                1366, 768, BufferedImage.TYPE_INT_RGB
        );

        RegionOfInterest roi = new RegionOfInterest(
                0.0, 0.5, 0.5, 0.5
        );

        ChatRegionExtractor extractor =
                new ChatRegionExtractor(roi);

        BufferedImage result = extractor.extract(source);

        assertEquals(683, result.getWidth());
        assertEquals(384, result.getHeight());
    }

    @Test
    void shouldReturnIndependentImage() {

        BufferedImage source = new BufferedImage(
                100, 100, BufferedImage.TYPE_INT_RGB
        );

        ChatRegionExtractor extractor =
                new ChatRegionExtractor(
                        new RegionOfInterest(0, 0, 1, 1)
                );

        BufferedImage result = extractor.extract(source);

        assertNotSame(source, result);
    }

    @Test
    void shouldRejectRegionOutsideImageBounds() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RegionOfInterest(
                        0.8, 0.8, 0.5, 0.5
                )
        );
    }

    @Test
    void shouldRejectNullImage() {

        ChatRegionExtractor extractor =
                new ChatRegionExtractor(
                        new RegionOfInterest(0, 0, 1, 1)
                );

        assertThrows(
                NullPointerException.class,
                () -> extractor.extract(null)
        );
    }
}
