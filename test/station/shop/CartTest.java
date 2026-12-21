package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

// Written by: Melih Kabukcu
class CartTest {
    private static final Product WATER = new Product(1, "Water 0.5 L", 1000, 100, 20);
    private static final Product OIL = new Product(5, "Motor Oil 1 L", 45000, 3, 5);

    @Test
    void addsLinesAndTotals() {
        Cart cart = new Cart();
        cart.add(WATER, 2);
        cart.add(OIL, 1);
        cart.add(WATER, 3);

        assertEquals(List.of(new Cart.Line(WATER, 5), new Cart.Line(OIL, 1)), cart.lines());
        assertEquals(5 * 1000 + 45000, cart.totalKurus());
    }

    @Test
    void cannotAddMoreThanStock() {
        Cart cart = new Cart();
        cart.add(OIL, 2);
        assertThrows(IllegalArgumentException.class, () -> cart.add(OIL, 2));
        assertEquals(2, cart.qtyOf(OIL.id()));
        assertThrows(IllegalArgumentException.class, () -> new Cart().add(OIL, 4));
    }

    @Test
    void rejectsZeroOrNegativeQuantity() {
        Cart cart = new Cart();
        assertThrows(IllegalArgumentException.class, () -> cart.add(WATER, 0));
        assertThrows(IllegalArgumentException.class, () -> cart.add(WATER, -1));
        assertTrue(cart.isEmpty());
    }

    @Test
    void removesAndClears() {
        Cart cart = new Cart();
        cart.add(WATER, 2);
        cart.add(OIL, 1);
        cart.remove(WATER.id());
        assertEquals(List.of(new Cart.Line(OIL, 1)), cart.lines());
        assertEquals(45000, cart.totalKurus());
        cart.clear();
        assertTrue(cart.isEmpty());
        assertEquals(0, cart.totalKurus());
    }
}
