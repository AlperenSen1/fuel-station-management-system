package station.plate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

// Written by: Melih Kabukçu
class PlateViewTest {

    @Test
    void filledLitresRoundDown() {
        assertEquals("0,00 L", PlateView.liters(0));
        assertEquals("37,41 L", PlateView.liters(37_412));
        assertEquals("99,99 L", PlateView.liters(99_999));
        assertEquals("250,00 L", PlateView.liters(250_000));
    }

    @Test
    void neededLitresRoundUp() {
        assertEquals("0,01 L", PlateView.litersUp(1));
        assertEquals("62,59 L", PlateView.litersUp(62_588));
        assertEquals("50,00 L", PlateView.litersUp(50_000));
        assertEquals("100,00 L", PlateView.litersUp(100_000));
    }
}
