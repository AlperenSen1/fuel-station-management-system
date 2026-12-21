package station.live;

// Written by: Emre Ayberk Koçaslan
/** A pump's state as seen by the cashier. */
public enum PumpStatus {
    OFFLINE,          // no connection
    IDLE,             // can start a new fill
    FILLING,          // filling
    WAITING_PAYMENT,  // fill finished, waiting for payment
    FAULT             // out of service
}
