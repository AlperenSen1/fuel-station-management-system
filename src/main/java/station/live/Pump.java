package station.live;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Kasanın bir pompa hakkında bildiği her şey.
 * Pompanın kendi thread'i bunu değiştirir, ekran da okur;
 * bu yüzden bütün metotlar synchronized.
 */
public class Pump {
    private static final String UNLOCK = "{\"type\":\"UNLOCK\"}";

    private final int number;
    private PumpStatus status = PumpStatus.OFFLINE;
    private PumpConnection connection; // null ise pompa bağlı değil
    private int saleId;                // ödenmemiş satışın id'si, 0 = ödenmemiş satış yok

    // Süren dolumun veya ödenmemiş satışın bilgileri
    private String plate = "";
    private String fuel = "";
    private int priceKurus;
    private String mode = "";
    private int target;
    private int ml;
    private int amountKurus;

    public Pump(int number) {
        this.number = number;
    }

    /** Veritabanındaki ödenmemiş satışı pompaya yükler. Varsa true döner. */
    public synchronized boolean loadUnpaidSale() throws SQLException {
        Sale sale = SaleDb.findUnpaidSale(number);
        if (sale == null) {
            saleId = 0;
            return false;
        }
        saleId = sale.id;
        plate = sale.plate;
        fuel = sale.fuel;
        priceKurus = sale.priceKurus;
        ml = sale.ml;
        amountKurus = sale.amountKurus;
        mode = "";
        target = 0;
        return true;
    }

    /** HELLO geldi. Ödenmemiş satış yoksa pompanın kilidini açar. */
    public synchronized void connect(PumpConnection newConnection) throws SQLException {
        if (connection != null) {
            throw new IllegalStateException("Pompa " + number + " zaten bağlı");
        }
        boolean unpaid = loadUnpaidSale();
        connection = newConnection;
        if (unpaid) {
            status = PumpStatus.WAITING_PAYMENT;
        } else {
            status = PumpStatus.IDLE;
            connection.send(UNLOCK);
        }
    }

    /** START geldi: dolum başlıyor. */
    public synchronized void start(String plate, String fuel, int priceKurus, String mode, int target) {
        if (status != PumpStatus.IDLE) {
            throw new IllegalStateException("Pompa " + number + " boşta değil");
        }
        plate = plate.replace(" ", "").toUpperCase(Locale.ROOT);
        if (plate.isEmpty()) {
            throw new IllegalArgumentException("Plaka boş olamaz");
        }
        if (!fuel.equals("GASOLINE95") && !fuel.equals("DIESEL") && !fuel.equals("LPG")) {
            throw new IllegalArgumentException("Geçersiz yakıt: " + fuel);
        }
        if (!mode.equals("LITERS") && !mode.equals("AMOUNT") && !mode.equals("FULL")) {
            throw new IllegalArgumentException("Geçersiz mod: " + mode);
        }
        if (priceKurus <= 0 || target < 0) {
            throw new IllegalArgumentException("Geçersiz fiyat veya hedef");
        }
        this.plate = plate;
        this.fuel = fuel;
        this.priceKurus = priceKurus;
        this.mode = mode;
        this.target = target;
        this.ml = 0;
        this.amountKurus = 0;
        status = PumpStatus.FILLING;
    }

    /** PROGRESS geldi: anlık litre ve tutarı günceller. */
    public synchronized void progress(int ml, int amountKurus) {
        if (status != PumpStatus.FILLING) {
            throw new IllegalStateException("Pompa " + number + " dolum yapmıyor");
        }
        if (ml < 0 || amountKurus < 0) {
            throw new IllegalArgumentException("Negatif değer olamaz");
        }
        this.ml = ml;
        this.amountKurus = amountKurus;
    }

    /** DONE geldi: satışı ödeme bekliyor olarak kaydeder. */
    public synchronized void done(int ml, int amountKurus) throws SQLException {
        if (status != PumpStatus.FILLING) {
            throw new IllegalStateException("Pompa " + number + " dolum yapmıyor");
        }
        if (ml < 0 || amountKurus < 0) {
            throw new IllegalArgumentException("Negatif değer olamaz");
        }
        saleId = SaleDb.saveSale(number, plate, fuel, ml, priceKurus, amountKurus);
        this.ml = ml;
        this.amountKurus = amountKurus;
        status = PumpStatus.WAITING_PAYMENT;
    }

    /** FAULT geldi: pompa servis dışı. */
    public synchronized void fault() {
        status = PumpStatus.FAULT;
    }

    /** FIXED geldi: pompa onarıldı. */
    public synchronized void fixed() {
        if (status != PumpStatus.FAULT) {
            throw new IllegalStateException("Pompa " + number + " arızalı değil");
        }
        if (saleId != 0) {
            status = PumpStatus.WAITING_PAYMENT;
        } else {
            status = PumpStatus.IDLE;
        }
    }

    /** Bağlantı koptu. Dolum sürüyorsa son PROGRESS değerleriyle kaydeder. */
    public synchronized void disconnect() {
        if (status == PumpStatus.FILLING && ml > 0) {
            try {
                saleId = SaleDb.saveSale(number, plate, fuel, ml, priceKurus, amountKurus);
            } catch (SQLException e) {
                System.out.println("Pompa " + number + " satışı kaydedilemedi: " + e.getMessage());
            }
        }
        status = PumpStatus.OFFLINE;
        connection = null;
    }

    /**
     * Kasada Nakit/Kart butonuna basıldı (payment = CASH veya CARD).
     * Ödeme alındıysa true döner. Pompa çevrimdışıyken de çalışır.
     */
    public synchronized boolean pay(String payment) throws SQLException {
        if (saleId == 0) {
            return false; // ödenecek satış yok
        }
        if (!SaleDb.pay(saleId, payment)) {
            return false; // bu satış zaten ödenmiş
        }
        saleId = 0;
        if (status == PumpStatus.WAITING_PAYMENT) {
            status = PumpStatus.IDLE; // arızalı veya çevrimdışıysa öyle kalır
        }
        if (connection != null) {
            connection.send(UNLOCK); // pompa yeni dolum yapabilir
        }
        return true;
    }

    public int getNumber() {
        return number;
    }

    public synchronized boolean hasUnpaidSale() {
        return saleId != 0;
    }

    public synchronized PumpStatus getStatus() {
        return status;
    }

    public synchronized String getPlate() {
        return plate;
    }

    public synchronized String getFuel() {
        return fuel;
    }

    public synchronized String getMode() {
        return mode;
    }

    public synchronized int getTarget() {
        return target;
    }

    public synchronized int getMl() {
        return ml;
    }

    public synchronized int getAmountKurus() {
        return amountKurus;
    }
}
