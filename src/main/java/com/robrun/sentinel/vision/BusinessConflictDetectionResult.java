
package com.robrun.sentinel.vision;

import java.awt.Rectangle;

/**
 * Resultado de la detección visual de un conflicto por negocios.
 */
public record BusinessConflictDetectionResult(
        boolean detected,
        int matchingPixels,
        Rectangle indicatorBounds
) {

    public BusinessConflictDetectionResult {
        if (matchingPixels < 0) {
            throw new IllegalArgumentException(
                    "La cantidad de píxeles no puede ser negativa."
            );
        }

        indicatorBounds = indicatorBounds == null
                ? null
                : new Rectangle(indicatorBounds);
    }

    @Override
    public Rectangle indicatorBounds() {
        return indicatorBounds == null
                ? null
                : new Rectangle(indicatorBounds);
    }
}
