
package com.robrun.sentinel.vision;

/**
 * Configuración de segmentación y detección geométrica
 * de alertas visuales.
 */
public record AlertDetectionConfig(

        // Primer rango HSV para el color rojo
        int lowerHue1,
        int upperHue1,

        // Segundo rango HSV para el color rojo
        int lowerHue2,
        int upperHue2,

        // Límites de saturación y luminosidad
        int minSaturation,
        int minValue,
        int maxSaturation,
        int maxValue,

        // Filtros geométricos
        double minArea,
        double minAspectRatio,

        // Kernel para operaciones morfológicas
        int kernelWidth,
        int kernelHeight

) {

    public AlertDetectionConfig {

        validateHue(lowerHue1);
        validateHue(upperHue1);
        validateHue(lowerHue2);
        validateHue(upperHue2);

        validateChannel(minSaturation);
        validateChannel(minValue);
        validateChannel(maxSaturation);
        validateChannel(maxValue);

        if (lowerHue1 > upperHue1 || lowerHue2 > upperHue2) {
            throw new IllegalArgumentException(
                    "Los límites HSV inferiores no pueden superar los superiores"
            );
        }

        if (minSaturation > maxSaturation || minValue > maxValue) {
            throw new IllegalArgumentException(
                    "Los límites mínimos HSV no pueden superar los máximos"
            );
        }

        if (minArea <= 0) {
            throw new IllegalArgumentException(
                    "El área mínima debe ser mayor que cero"
            );
        }

        if (minAspectRatio <= 0) {
            throw new IllegalArgumentException(
                    "La relación de aspecto debe ser mayor que cero"
            );
        }

        if (kernelWidth <= 0 || kernelHeight <= 0) {
            throw new IllegalArgumentException(
                    "Las dimensiones del kernel deben ser positivas"
            );
        }
    }

    private static void validateHue(int hue) {
        if (hue < 0 || hue > 180) {
            throw new IllegalArgumentException(
                    "El valor Hue debe estar entre 0 y 180"
            );
        }
    }

    private static void validateChannel(int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException(
                    "Los canales Saturation y Value deben estar entre 0 y 255"
            );
        }
    }

    /**
     * Configuración inicial validada con imágenes sintéticas.
     */
    public static AlertDetectionConfig defaultConfig() {
        return new AlertDetectionConfig(
                0, 10,
                170, 180,
                100, 80,
                255, 255,
                250,
                2.0,
                5, 3
        );
    }
}
