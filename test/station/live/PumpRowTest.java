package station.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

// Written by: Emre Ayberk Koçaslan
class PumpRowTest {

    @Test
    void litersModePercentUsesMl() {
        assertEquals(25, PumpRow.percent("LITERS", 40000, 10000, 46000));
    }

    @Test
    void amountModePercentUsesAmount() {
        assertEquals(50, PumpRow.percent("AMOUNT", 10000, 1000, 5000));
    }

    @Test
    void percentNeverGoesOver100() {
        assertEquals(100, PumpRow.percent("LITERS", 40000, 40500, 186300));
    }

    @Test
    void statusTexts() {
        assertEquals("Offline", PumpRow.statusText(PumpStatus.OFFLINE));
        assertEquals("Awaiting payment", PumpRow.statusText(PumpStatus.WAITING_PAYMENT));
    }
}
