
package com.robrun.sentinel.ocr;

import java.util.Objects;

public class OcrTextCleaner {

    public String clean(String text) {

        Objects.requireNonNull(
                text,
                "El texto no puede ser null"
        );

        String cleaned = text;

        // 1. Eliminar números accidentales antes del nombre del usuario.
        // Ejemplo: "base de 6 ema" -> "base de ema".
        cleaned = cleaned.replaceAll(
                "(?iu)(base\\s+de\\s+)\\d+\\s+",
                "$1"
        );

        // 2. Eliminar signos de puntuación espurios
        // al principio del nombre del usuario.
        // Ejemplo: "base de ) ema" -> "base de ema".
        cleaned = cleaned.replaceAll(
                "(?iu)(base\\s+de\\s+)[\\p{P}\\p{S}]+\\s*",
                "$1"
        );

        // 3. Eliminar una letra aislada al principio del nombre.
        // Ejemplo: "base de Y Vigo" -> "base de Vigo".
        // No elimina letras que formen parte de una palabra.
        cleaned = cleaned.replaceAll(
                "(?iu)(base\\s+de\\s+)\\p{L}\\s+(?=\\p{L})",
                "$1"
        );

        // 4. Corregir símbolos OCR confundidos con #.
        // Ejemplos: "$35" -> "#35", "+35" -> "#35".
        cleaned = cleaned.replaceAll(
                "[\\$+](?=\\s*\\d)",
                "#"
        );

        // 5. Corregir la confusión entre # y el número 4.
        // Ejemplo: "435 está siendo vulnerada" -> "#35".
        cleaned = cleaned.replaceAll(
                "(?iu)(?<![#\\d])4(\\d{2})(?=\\s+está\\s+siendo\\s+vulnerada)",
                "#$1"
        );

        // 6. Recuperar # cuando Tesseract omite el símbolo.
        // Ejemplo: "35 está siendo vulnerada" -> "#35".
        cleaned = cleaned.replaceAll(
                "(?iu)(?<![#\\d])(\\d{2})(?=\\s+está\\s+siendo\\s+vulnerada)",
                "#$1"
        );

        // 7. Normalizar espacios.
        cleaned = cleaned.replaceAll(
                "\\s+",
                " "
        ).trim();

        return cleaned;
    }
}
