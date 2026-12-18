
package com.robrun.sentinel.vision;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class AlertCandidateVisualizer {

    public BufferedImage draw(
            BufferedImage original,
            List<AlertCandidate> candidates
    ) {

        BufferedImage result = new BufferedImage(
                original.getWidth(),
                original.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = result.createGraphics();

        try {
            graphics.drawImage(original, 0, 0, null);

            graphics.setColor(Color.GREEN);
            graphics.setStroke(new BasicStroke(3));

            for (AlertCandidate candidate : candidates) {

                graphics.drawRect(
                        candidate.x(),
                        candidate.y(),
                        candidate.width(),
                        candidate.height()
                );
            }

        } finally {
            graphics.dispose();
        }

        return result;
    }

    public void save(
            BufferedImage original,
            List<AlertCandidate> candidates,
            Path destination
    ) throws IOException {

        Path parent = destination.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        BufferedImage result = draw(original, candidates);

        boolean saved = ImageIO.write(
                result,
                "png",
                destination.toFile()
        );

        if (!saved) {
            throw new IOException(
                    "No fue posible guardar la imagen de detección"
            );
        }
    }
}
