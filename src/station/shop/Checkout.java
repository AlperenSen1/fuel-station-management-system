package station.shop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.YearMonth;
import station.common.Db;

// Written by: Melih Kabukcu
/** Completes a shop sale: sale, items, stock and discount in one transaction. */
public final class Checkout {
    private Checkout() {
    }

    /** Summary of a sale. payment is null when the discount covered all of it. */
    public record Receipt(long saleId, String plate, long totalKurus, long discountKurus, Payment payment) {
        public long paidKurus() {
            return totalKurus - discountKurus;
        }
    }

    /**
     * With a plate, min(balance, basket total) is deducted and the rest is paid by cash or card.
     * If nothing is left, the payment type is ignored. On any error (stock, missing payment type,
     * invalid plate, changed balance) nothing is recorded and the stock is unchanged.
     *
     * @param plateInput the typed plate; empty means no discount
     * @param payment CASH or CARD for the rest; may be null if the discount covers all
     * @param shownDiscountKurus discount shown to the cashier. If the balance changed since then,
     * nothing is sold, so no other amount than the confirmed one is recorded.
     */
    public static Receipt complete(Cart cart, String plateInput, Payment payment, long shownDiscountKurus)
            throws SQLException {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("The basket is empty.");
        }
        String plate = Plates.normalize(plateInput);
        long total = cart.totalKurus();

        try (Connection c = Db.connect()) {
            // Db.connect() is IMMEDIATE: the write lock is taken when the transaction starts, so no other
            // write can happen after the balance is read.
            c.setAutoCommit(false);
            try {
                long discount = 0;
                if (plate != null) {
                    discount = Math.min(Discount.of(c, plate, YearMonth.now()).balanceKurus(), total);
                }
                if (discount != shownDiscountKurus) {
                    throw new IllegalArgumentException("The discount balance changed: screen showed "
                            + Money.format(shownDiscountKurus) + ", now it is " + Money.format(discount)
                            + ". Check the amount and try again.");
                }
                Payment paidWith = null;
                if (discount < total) {
                    if (payment == null) {
                        throw new IllegalArgumentException(
                                "Choose cash or card for the remaining " + Money.format(total - discount) + ".");
                    }
                    paidWith = payment;
                }

                long saleId = insertSale(c, plate, total, discount, paidWith);
                for (Cart.Line line : cart.lines()) {
                    takeFromStock(c, line);
                    insertItem(c, saleId, line);
                }
                c.commit();
                return new Receipt(saleId, plate, total, discount, paidWith);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static long insertSale(Connection c, String plate, long total, long discount, Payment payment)
            throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "INSERT INTO shop_sale (plate, total_kurus, discount_kurus, payment) VALUES (?, ?, ?, ?)")) {
            s.setString(1, plate);
            s.setLong(2, total);
            s.setLong(3, discount);
            if (payment == null) {
                s.setNull(4, Types.VARCHAR);
            } else {
                s.setString(4, payment.name());
            }
            s.executeUpdate();
        }
        try (PreparedStatement s = c.prepareStatement("SELECT last_insert_rowid()");
             ResultSet r = s.executeQuery()) {
            r.next();
            return r.getLong(1);
        }
    }

    /** If the stock is too low the row is not updated and the sale is rolled back. */
    private static void takeFromStock(Connection c, Cart.Line line) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "UPDATE product SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            s.setInt(1, line.qty());
            s.setLong(2, line.product().id());
            s.setInt(3, line.qty());
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("Not enough stock of " + line.product().name()
                        + ". Refresh the product list and check the basket.");
            }
        }
    }

    private static void insertItem(Connection c, long saleId, Cart.Line line) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "INSERT INTO shop_sale_item (sale_id, product_id, qty, price_kurus) VALUES (?, ?, ?, ?)")) {
            s.setLong(1, saleId);
            s.setLong(2, line.product().id());
            s.setInt(3, line.qty());
            s.setLong(4, line.product().priceKurus());
            s.executeUpdate();
        }
    }
}
