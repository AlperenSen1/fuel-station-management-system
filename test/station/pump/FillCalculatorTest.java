package station.pump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

// Written by: Alperen Sen
class FillCalculatorTest {

    // 2 liters at 46.00 TL must cost 92.00 TL.
    @Test
    void literOrderStopsAtTheLiters() {
        FillCalculator fill = new FillCalculator(4600, false, 2000);
        while (!fill.isFinished()) {
            fill.pumpOneStep();
        }
        assertEquals(2000, fill.pumpedMilliliters());
        assertEquals(9200, fill.costInKurus());
    }

    // A 100 TL order must end at exactly 100 TL.
    @Test
    void moneyOrderStopsAtTheMoney() {
        FillCalculator fill = new FillCalculator(4600, true, 10000);
        while (!fill.isFinished()) {
            fill.pumpOneStep();
        }
        assertEquals(2174, fill.pumpedMilliliters());
        assertEquals(10000, fill.costInKurus());
    }
}
