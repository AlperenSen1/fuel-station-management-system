package station.shop;

// Written by: Melih Kabukcu
/** A row of the product table. The price is in kurus. */
public record Product(long id, String name, long priceKurus, int stock, int minStock) {

    /** A warning is shown when the stock is below the minimum. */
    public boolean belowMin() {
        return stock < minStock;
    }
}
