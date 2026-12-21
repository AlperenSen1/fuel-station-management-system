package station.pump;

// Written by: Alperen Sen
// Calculates one fill;
public class FillCalculator {
    private static final int MILLILITERS_PER_STEP = 500;

    private final int pricePerLiterInKurus;
    private final boolean isOrderedByMoney; // customers may order by money or by liters
    private final int targetCostInKurus;
    private final int targetMilliliters;
    private int pumpedMilliliters;

    // requestedValue is in kurus for a money order, otherwise in milliliters.
    public FillCalculator(int pricePerLiterInKurus, boolean isOrderedByMoney, int requestedValue) {
        this.pricePerLiterInKurus = pricePerLiterInKurus;
        this.isOrderedByMoney = isOrderedByMoney;
        if (isOrderedByMoney) {
            targetCostInKurus = requestedValue;
            targetMilliliters = (int) Math.round(requestedValue * 1000.0 / pricePerLiterInKurus);
        } else {
            targetCostInKurus = 0;
            targetMilliliters = requestedValue;
        }
    }

    public void pumpOneStep() {
        pumpedMilliliters = Math.min(pumpedMilliliters + MILLILITERS_PER_STEP, targetMilliliters);
    }

    public boolean isFinished() {
        return pumpedMilliliters >= targetMilliliters;
    }

    public int costInKurus() {
        if (isOrderedByMoney && isFinished()) {
            return targetCostInKurus;
        }
        return (int) Math.round(pumpedMilliliters * (double) pricePerLiterInKurus / 1000);
    }

    public int targetMilliliters() {
        return targetMilliliters;
    }

    public int pumpedMilliliters() {
        return pumpedMilliliters;
    }
}
