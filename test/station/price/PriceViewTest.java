package station.price;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

// Written by: Emre Ayberk Koçaslan
class PriceViewTest {

    @Test
    void validPricesAreConvertedToKurus() {
        assertEquals(4550, PriceView.parseKurus("45,50"));
        assertEquals(4550, PriceView.parseKurus("45.5"));
        assertEquals(4600, PriceView.parseKurus(" 46 "));
        assertEquals(1, PriceView.parseKurus("0,01"));
    }

    @Test
    void invalidPricesAreRejected() {
        assertEquals(-1, PriceView.parseKurus(""));
        assertEquals(-1, PriceView.parseKurus("abc"));
        assertEquals(-1, PriceView.parseKurus("-5"));
        assertEquals(-1, PriceView.parseKurus("0"));
        assertEquals(-1, PriceView.parseKurus("45,555")); // more than 2 decimals
        assertEquals(-1, PriceView.parseKurus("1,2,3"));
        assertEquals(-1, PriceView.parseKurus("99999999999")); // too large
    }
}
