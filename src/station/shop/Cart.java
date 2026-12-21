package station.shop;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Written by: Melih Kabukçu
/** The shop basket. Does not touch the database; Checkout records the sale. */
public class Cart {

    /** A product in the basket. The price is the one at the time it was added. */
    public record Line(Product product, int qty) {
        public long amountKurus() {
            return product.priceKurus() * qty;
        }
    }

    private final Map<Long, Line> lines = new LinkedHashMap<>();

    /** Adding a product again raises its quantity, never above the stock. */
    public void add(Product product, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        int newQty = qtyOf(product.id()) + qty;
        if (newQty > product.stock()) {
            throw new IllegalArgumentException(
                    product.name() + " has only " + product.stock() + " in stock.");
        }
        lines.put(product.id(), new Line(product, newQty));
    }

    public void remove(long productId) {
        lines.remove(productId);
    }

    public void clear() {
        lines.clear();
    }

    public int qtyOf(long productId) {
        Line line = lines.get(productId);
        return line == null ? 0 : line.qty();
    }

    public List<Line> lines() {
        return List.copyOf(lines.values());
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public long totalKurus() {
        long total = 0;
        for (Line line : lines.values()) {
            total += line.amountKurus();
        }
        return total;
    }
}
