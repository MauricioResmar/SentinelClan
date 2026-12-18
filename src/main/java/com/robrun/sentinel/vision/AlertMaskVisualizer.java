
package com.robrun.sentinel.vision;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AlertMaskVisualizer {

    public void save(BufferedImage mask, Path destination)
            throws IOException {

        Path parent = destination.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        boolean saved = ImageIO.write(mask, "png", destination.toFile());

        if (!saved) {
            throw new IOException("No fue posible guardar la máscara PNG");
        }
    }
}
