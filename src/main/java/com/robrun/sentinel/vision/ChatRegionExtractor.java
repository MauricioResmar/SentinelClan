
package com.robrun.sentinel.vision;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class ChatRegionExtractor {

    private final RegionOfInterest region;

    public ChatRegionExtractor(RegionOfInterest region) {
        this.region = Objects.requireNonNull(region);
    }

    public BufferedImage extract(BufferedImage source) {

        Objects.requireNonNull(source, "La imagen no puede ser null");

        int imageWidth = source.getWidth();
        int imageHeight = source.getHeight();

        int x = (int) Math.floor(region.x() * imageWidth);
        int y = (int) Math.floor(region.y() * imageHeight);

        int right = (int) Math.ceil(
                (region.x() + region.width()) * imageWidth
        );

        int bottom = (int) Math.ceil(
                (region.y() + region.height()) * imageHeight
        );

        int width = right - x;
        int height = bottom - y;

        BufferedImage extracted = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = extracted.createGraphics();

        try {
            graphics.drawImage(
                    source,
                    0, 0, width, height,
                    x, y, right, bottom,
                    null
            );
        } finally {
            graphics.dispose();
        }

        return extracted;
    }
}
