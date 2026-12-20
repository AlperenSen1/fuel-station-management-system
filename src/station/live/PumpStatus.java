package station.live;

/** Bir pompanın kasadan görünen durumu. */
public enum PumpStatus {
    OFFLINE,          // bağlantı yok (çevrimdışı)
    IDLE,             // boşta, yeni dolum yapabilir
    FILLING,          // dolum yapıyor
    WAITING_PAYMENT,  // dolum bitti, ödeme bekleniyor
    FAULT             // arızalı (servis dışı)
}
