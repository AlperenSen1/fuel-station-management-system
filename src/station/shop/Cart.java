package station.shop;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Kasadaki market sepeti. Veritabanına dokunmaz; satış Checkout ile kaydedilir. */
public class Cart {

    /** Sepetteki bir ürün ve adedi. Fiyat, ürünün sepete eklendiği andaki fiyatıdır. */
    public record Line(Product product, int qty) {
        public long amountKurus() {
            return product.priceKurus() * qty;
        }
    }

    private final Map<Long, Line> lines = new LinkedHashMap<>();

    /** Aynı ürün tekrar eklenirse adedi artar. Sepetteki toplam adet stoğu geçemez. */
    public void add(Product product, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Adet en az 1 olmalı.");
        }
        int newQty = qtyOf(product.id()) + qty;
        if (newQty > product.stock()) {
            throw new IllegalArgumentException(
                    product.name() + " için stokta yalnızca " + product.stock() + " adet var.");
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
