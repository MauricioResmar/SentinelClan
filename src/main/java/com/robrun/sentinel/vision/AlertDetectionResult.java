
package com.robrun.sentinel.vision;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

public record AlertDetectionResult(
        BufferedImage mask,
        List<AlertCandidate> candidates
) {
    public AlertDetectionResult {
        Objects.requireNonNull(mask, "La máscara no puede ser null");
        candidates = List.copyOf(candidates);
    }
}
