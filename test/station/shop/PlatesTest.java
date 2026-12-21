package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import org.junit.jupiter.api.Test;

// Written by: Melih Kabukçu
class PlatesTest {

    @Test
    void removesSpacesAndUppercases() {
        assertEquals("34ABC123", Plates.normalize("34ABC123"));
        assertEquals("34ABC123", Plates.normalize(" 34 abc\t123 "));
        assertEquals("06XYZ06", Plates.normalize("06xyz06"));
    }

    @Test
    void turkishLocaleDoesNotTurnIIntoDottedI() {
        Locale old = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertEquals("34BIR12", Plates.normalize("34bir12"));
        } finally {
            Locale.setDefault(old);
        }
    }

    @Test
    void blankMeansNoPlate() {
        assertNull(Plates.normalize(null));
        assertNull(Plates.normalize(""));
        assertNull(Plates.normalize("   "));
    }

    @Test
    void rejectsOtherCharacters() {
        assertThrows(IllegalArgumentException.class, () -> Plates.normalize("34-ABC-123"));
        assertThrows(IllegalArgumentException.class, () -> Plates.normalize("34ÇİĞ12"));
    }
}
