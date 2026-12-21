package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

// Written by: Melih Kabukçu
class MoneyTest {

    @Test
    void parsesLiraAndKurus() {
        assertEquals(4500, Money.parse("45"));
        assertEquals(4550, Money.parse("45,5"));
        assertEquals(4550, Money.parse("45,50"));
        assertEquals(4505, Money.parse("45.05"));
        assertEquals(4550, Money.parse(" 45,50 TL "));
        assertEquals(0, Money.parse("0"));
    }

    @Test
    void rejectsInvalidAmounts() {
        for (String bad : new String[] {"", "  ", "-5", "abc", "45,505", "1.000,50", "45,", ",50", "1234567890"}) {
            assertThrows(IllegalArgumentException.class, () -> Money.parse(bad), bad);
        }
        assertThrows(IllegalArgumentException.class, () -> Money.parse(null));
    }

    @Test
    void formatsKurus() {
        assertEquals("45,50 TL", Money.format(4550));
        assertEquals("2000,00 TL", Money.format(200_000));
        assertEquals("0,05 TL", Money.format(5));
        assertEquals("45,50", Money.plain(4550));
        assertEquals(4550, Money.parse(Money.plain(4550)));
    }
}
