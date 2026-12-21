// Written by: Alperen Sen
package station.pump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FillCalculatorTest {
    FillCalculator literOrder;
    FillCalculator moneyOrder;

    // Runs before every test: prepare a 2 liter order and a 100 TL order at 46.00 TL.
    @BeforeEach
    void prepareOrders() {
        literOrder = new FillCalculator(4600, false, 2000);
        moneyOrder = new FillCalculator(4600, true, 10000);
    }

    // 2 liters at 46.00 TL must cost 92.00 TL.
    @Test
    void literOrderStopsAtTheLiters() {
        while (!literOrder.isFinished()) {
            literOrder.pumpOneStep();
        }
        assertEquals(2000, literOrder.pumpedMilliliters());
        assertEquals(9200, literOrder.costInKurus());
    }

    // A 100 TL order must end at exactly 100 TL.
    @Test
    void moneyOrderStopsAtTheMoney() {
        while (!moneyOrder.isFinished()) {
            moneyOrder.pumpOneStep();
        }
        assertEquals(2174, moneyOrder.pumpedMilliliters());
        assertEquals(10000, moneyOrder.costInKurus());
    }
}
