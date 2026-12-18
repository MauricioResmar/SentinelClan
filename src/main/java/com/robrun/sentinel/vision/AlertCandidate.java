
package com.robrun.sentinel.vision;

public record AlertCandidate(
        int x,
        int y,
        int width,
        int height
) {
    public AlertCandidate {
        if (x < 0 || y < 0 || width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Dimensiones del candidato inválidas"
            );
        }
    }
}
