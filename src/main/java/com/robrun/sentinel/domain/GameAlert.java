
package com.robrun.sentinel.domain;

import java.time.LocalTime;
import java.util.Objects;

public record GameAlert(
        LocalTime detectedAt,
        String userName,
        String location,
        int baseId,
        String rawMessage
) {

    public GameAlert {

        Objects.requireNonNull(
                detectedAt,
                "La hora no puede ser null"
        );

        Objects.requireNonNull(
                userName,
                "El nombre del usuario no puede ser null"
        );

        Objects.requireNonNull(
                location,
                "La ubicación no puede ser null"
        );

        Objects.requireNonNull(
                rawMessage,
                "El mensaje original no puede ser null"
        );

        if (userName.isBlank() || location.isBlank() || rawMessage.isBlank()) {
            throw new IllegalArgumentException(
                    "Los campos de texto no pueden estar vacíos"
            );
        }

        if (baseId < 10 || baseId > 99) {
            throw new IllegalArgumentException(
                    "El identificador de la base debe tener dos cifras"
            );
        }
    }
}
