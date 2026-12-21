package station.live;

import java.sql.SQLException;
import java.util.Locale;

// Written by: Emre Ayberk Koçaslan
/**
 * Everything the cashier knows about one pump.
 * The pump's own thread changes it and the screen reads it,
 * so all methods are synchronized.
 */
public class Pump {
    private static final String UNLOCK = "{\"type\":\"UNLOCK\"}";

    private final int number;
    private PumpStatus status = PumpStatus.OFFLINE;
    private PumpConnection connection; // null when the pump is not connected
    private int saleId;                // id of the unpaid sale, 0 = none

    // The running fill or the unpaid sale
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

    /** Loads the unpaid sale from the database. Returns true if there is one. */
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

    /** HELLO received. Unlocks the pump if it has no unpaid sale. */
    public synchronized void connect(PumpConnection newConnection) throws SQLException {
        if (connection != null) {
            throw new IllegalStateException("Pump " + number + " is already connected");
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

    /** START received: filling begins. */
    public synchronized void start(String plate, String fuel, int priceKurus, String mode, int target) {
        if (status != PumpStatus.IDLE) {
            throw new IllegalStateException("Pump " + number + " is not idle");
        }
        plate = plate.replace(" ", "").toUpperCase(Locale.ROOT);
        if (plate.isEmpty()) {
            throw new IllegalArgumentException("Plate cannot be empty");
        }
        if (!fuel.equals("GASOLINE95") && !fuel.equals("DIESEL") && !fuel.equals("LPG")) {
            throw new IllegalArgumentException("Invalid fuel: " + fuel);
        }
        if (!mode.equals("LITERS") && !mode.equals("AMOUNT")) {
            throw new IllegalArgumentException("Invalid mode: " + mode);
        }
        if (priceKurus <= 0 || target <= 0) {
            throw new IllegalArgumentException("Invalid price or target");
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

    /** PROGRESS received: updates the liters and amount. */
    public synchronized void progress(int ml, int amountKurus) {
        if (status != PumpStatus.FILLING) {
            throw new IllegalStateException("Pump " + number + " is not filling");
        }
        if (ml < 0 || amountKurus < 0) {
            throw new IllegalArgumentException("Value cannot be negative");
        }
        this.ml = ml;
        this.amountKurus = amountKurus;
    }

    /** DONE received: saves the sale as waiting for payment. */
    public synchronized void done(int ml, int amountKurus) throws SQLException {
        if (status != PumpStatus.FILLING) {
            throw new IllegalStateException("Pump " + number + " is not filling");
        }
        if (ml < 0 || amountKurus < 0) {
            throw new IllegalArgumentException("Value cannot be negative");
        }
        saleId = SaleDb.saveSale(number, plate, fuel, ml, priceKurus, amountKurus);
        this.ml = ml;
        this.amountKurus = amountKurus;
        status = PumpStatus.WAITING_PAYMENT;
    }

    /** FAULT received: the pump is out of service. */
    public synchronized void fault() {
        status = PumpStatus.FAULT;
    }

    /** FIXED received: the pump is repaired. */
    public synchronized void fixed() {
        if (status != PumpStatus.FAULT) {
            throw new IllegalStateException("Pump " + number + " is not out of service");
        }
        if (saleId != 0) {
            status = PumpStatus.WAITING_PAYMENT;
        } else {
            status = PumpStatus.IDLE;
        }
    }

    /** Connection lost. A running fill is saved with the last PROGRESS values. */
    public synchronized void disconnect() {
        if (status == PumpStatus.FILLING && ml > 0) {
            try {
                saleId = SaleDb.saveSale(number, plate, fuel, ml, priceKurus, amountKurus);
            } catch (SQLException e) {
                System.out.println("Pump " + number + ": the sale could not be saved: " + e.getMessage());
            }
        }
        status = PumpStatus.OFFLINE;
        connection = null;
    }

    /**
     * Cash or Card was pressed at the cashier (payment = CASH or CARD).
     * Returns true when paid. Also works while the pump is offline.
     */
    public synchronized boolean pay(String payment) throws SQLException {
        if (saleId == 0) {
            return false; // nothing to pay
        }
        if (!SaleDb.pay(saleId, payment)) {
            return false; // already paid
        }
        saleId = 0;
        if (status == PumpStatus.WAITING_PAYMENT) {
            status = PumpStatus.IDLE; // a faulty or offline pump stays so
        }
        if (connection != null) {
            connection.send(UNLOCK); // the pump may start a new fill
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
