package station.shop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.YearMonth;
import station.common.Db;

/** Market satışını tamamlar: satış, kalemler, stok düşümü ve indirim tek transaction'da. */
public final class Checkout {
    private Checkout() {
    }

    /** Tamamlanan satışın özeti. payment null ise tamamı indirimle ödenmiştir. */
    public record Receipt(long saleId, String plate, long totalKurus, long discountKurus, Payment payment) {
        public long paidKurus() {
            return totalKurus - discountKurus;
        }
    }

    /**
     * Plaka girilmişse bakiyeden min(bakiye, sepet toplamı) düşülür, kalanı nakit veya kartla alınır.
     * Kalan sıfırsa verilen ödeme türü yok sayılır. Herhangi bir hata olursa (yetersiz stok, ödeme
     * türü seçilmemiş, geçersiz plaka, bakiye değişmiş) hiçbir kayıt oluşmaz ve stok değişmez.
     *
     * @param plateInput kullanıcının yazdığı plaka; boşsa indirimsiz satış
     * @param payment kalan tutar için CASH veya CARD; tamamı indirimle ödenecekse null olabilir
     * @param shownDiscountKurus kasiyere gösterilen indirim. Bakiye o andan beri değiştiyse (ör. pompada
     *     ödeme alındı) kasiyerin onayladığından farklı bir tutar kaydedilmesin diye satış yapılmaz.
     */
    public static Receipt complete(Cart cart, String plateInput, Payment payment, long shownDiscountKurus)
            throws SQLException {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("Sepet boş.");
        }
        String plate = Plates.normalize(plateInput);
        long total = cart.totalKurus();

        try (Connection c = Db.connect()) {
            // Db.connect() IMMEDIATE kipinde: transaction başlarken yazma kilidi alınır, bakiye
            // okunduktan sonra başka bir yazma araya giremez.
            c.setAutoCommit(false);
            try {
                long discount = 0;
                if (plate != null) {
                    discount = Math.min(Discount.of(c, plate, YearMonth.now()).balanceKurus(), total);
                }
                if (discount != shownDiscountKurus) {
                    throw new IllegalArgumentException("İndirim bakiyesi değişti: ekranda "
                            + Money.format(shownDiscountKurus) + ", şu an " + Money.format(discount)
                            + ". Tutarı kontrol edip tekrar deneyin.");
                }
                Payment paidWith = null;
                if (discount < total) {
                    if (payment == null) {
                        throw new IllegalArgumentException(
                                "Kalan " + Money.format(total - discount) + " için nakit veya kart seçin.");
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

    /** Stok yetmiyorsa satır güncellenmez ve satış geri alınır. */
    private static void takeFromStock(Connection c, Cart.Line line) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "UPDATE product SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            s.setInt(1, line.qty());
            s.setLong(2, line.product().id());
            s.setInt(3, line.qty());
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("Stokta yeterli " + line.product().name()
                        + " yok. Ürün listesini yenileyip sepeti kontrol edin.");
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
