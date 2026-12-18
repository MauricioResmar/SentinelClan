
package com.robrun.sentinel.vision;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class AlertCandidateExtractor {

    private static final int HORIZONTAL_PADDING = 20;
    private static final int VERTICAL_PADDING = 12;

    public BufferedImage extract(
            BufferedImage source,
            AlertCandidate candidate
    ) {
        Objects.requireNonNull(source, "La imagen no puede ser null");
        Objects.requireNonNull(candidate, "El candidato no puede ser null");

        int imageWidth = source.getWidth();
        int imageHeight = source.getHeight();

        // Agregamos margen alrededor del candidato.
        int x = Math.max(0, candidate.x() - HORIZONTAL_PADDING);
        int y = Math.max(0, candidate.y() - VERTICAL_PADDING);

        int right = Math.min(
                imageWidth,
                candidate.x() + candidate.width() + HORIZONTAL_PADDING
        );

        int bottom = Math.min(
                imageHeight,
                candidate.y() + candidate.height() + VERTICAL_PADDING
        );

        int width = right - x;
        int height = bottom - y;

        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "El candidato no tiene dimensiones válidas dentro de la imagen."
            );
        }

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
