package station.shop;

/** product tablosundaki bir satır. Fiyat kuruş cinsindendir. */
public record Product(long id, String name, long priceKurus, int stock, int minStock) {

    /** Stok eşiğin altındaysa uyarı gösterilir. */
    public boolean belowMin() {
        return stock < minStock;
    }
}
