
package com.robrun.sentinel.ocr;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class ImagePreprocessor {

    private static final int SCALE_FACTOR = 3;

    public BufferedImage preprocess(BufferedImage source) {

        Objects.requireNonNull(
                source,
                "La imagen no puede ser null"
        );

        int width = source.getWidth() * SCALE_FACTOR;
        int height = source.getHeight() * SCALE_FACTOR;

        BufferedImage grayscale = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D graphics = grayscale.createGraphics();

        try {
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            graphics.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );

            graphics.drawImage(
                    source,
                    0,
                    0,
                    width,
                    height,
                    null
            );

        } finally {
            graphics.dispose();
        }

        return grayscale;
    }
}
