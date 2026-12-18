
package com.robrun.sentinel.vision;

public record RegionOfInterest(
        double x,
        double y,
        double width,
        double height
) {

    public RegionOfInterest {
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || x + width > 1 || y + height > 1) {
            throw new IllegalArgumentException(
                    "La región debe estar dentro de los límites de la imagen"
            );
        }
    }
}
