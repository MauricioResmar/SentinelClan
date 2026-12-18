
package com.robrun.sentinel.ocr;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OcrTextCleanerTest {

    private OcrTextCleaner textCleaner;

    @BeforeEach
    void setUp() {
        textCleaner = new OcrTextCleaner();
    }

    @Test
    void shouldRemoveAccidentalNumberBeforeUserName() {

        String input =
                "16:52 ¡La base de 6 ema en Tierras Altas #35 está siendo vulnerada!";

        assertEquals(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldRemoveIsolatedLeadingLetterFromUserName() {

        String input =
                "23:28 ¡La base de Y Vigo en Tierras Altas #40 está siendo vulnerada!";

        assertEquals(
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldRemoveLeadingPunctuationFromUserName() {

        String input =
                "16:52 ¡La base de ) ema en Tierras Altas #35 está siendo vulnerada!";

        assertEquals(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldPreserveYWhenItIsPartOfUserName() {

        String input =
                "16:52 ¡La base de Yago en Tierras Altas #35 está siendo vulnerada!";

        assertEquals(input, textCleaner.clean(input));
    }

    @Test
    void shouldPreserveMultiWordUserName() {

        String input =
                "16:52 ¡La base de Mary Jane en Tierras Altas #35 está siendo vulnerada!";

        assertEquals(input, textCleaner.clean(input));
    }

    @Test
    void shouldConvertDollarSymbolToHash() {

        String input =
                "23:28 ¡La base de Vigo en Tierras Altas $40 está siendo vulnerada!";

        assertEquals(
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldConvertPlusSymbolToHash() {

        String input =
                "16:52 ¡La base de ema en Tierras Altas +35 está siendo vulnerada!";

        assertEquals(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldConvertOcrDigitFourToHashForIdentifierThirtyFive() {

        String input =
                "16:52 ¡La base de ema en Tierras Altas 435 está siendo vulnerada!";

        assertEquals(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldConvertOcrDigitFourToHashForIdentifierForty() {

        String input =
                "23:28 ¡La base de Vigo en Tierras Altas 440 está siendo vulnerada!";

        assertEquals(
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldAddHashWhenOcrOmitsIdentifierSymbol() {

        String input =
                "16:52 ¡La base de ema en Tierras Altas 35 está siendo vulnerada!";

        assertEquals(
                "16:52 ¡La base de ema en Tierras Altas #35 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldPreserveExistingHashSymbol() {

        String input =
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!";

        assertEquals(input, textCleaner.clean(input));
    }

    @Test
    void shouldPreserveThreeDigitIdentifierForParserValidation() {

        String input =
                "23:28 ¡La base de Vigo en Tierras Altas #135 está siendo vulnerada!";

        assertEquals(input, textCleaner.clean(input));
    }

    @Test
    void shouldNormalizeMultipleSpaces() {

        String input =
                "23:28    ¡La   base de Vigo   en Tierras Altas   #40 está siendo vulnerada!";

        assertEquals(
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldApplyMultipleCorrectionsInSameMessage() {

        String input =
                "23:28 ¡La base de 6 ) Vigo en Tierras Altas 440 está siendo vulnerada!";

        assertEquals(
                "23:28 ¡La base de Vigo en Tierras Altas #40 está siendo vulnerada!",
                textCleaner.clean(input)
        );
    }

    @Test
    void shouldThrowExceptionWhenTextIsNull() {

        assertThrows(
                NullPointerException.class,
                () -> textCleaner.clean(null)
        );
    }
}
