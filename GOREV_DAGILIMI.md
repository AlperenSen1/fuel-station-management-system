# Akaryakıt İstasyonu Yönetim Sistemi – Görev Dağılımı

1 kasa programı (Swing) + 6 pompa programı (konsol). Java 17, Swing, Eclipse, JUnit 5, SQLite (JDBC), Gson.

| Kişi | Alan | Adım |
|---|---|---|
| AlperenSen1 | Pompa programı, tank yönetimi, günlük rapor | 7 |
| Ayberk330 | Kasa TCP sunucusu, canlı pompa ekranı, ödeme, yakıt fiyatı | 7 |
| Melih-Kabukcu | Market, stok, plaka takibi, market indirimi | 7 |

Kimse kimsenin kodunu çağırmaz. Parçalar yalnızca aşağıdaki **veritabanı** ve **TCP mesajları** üzerinden konuşur.

---

## 0. Ortak İskelet (depoda hazır)

Aşağıdakiler **üçü de onaylamadan değiştirilmez.** JDK 17 veya üstü ve Eclipse gerekir.

- `.project`, `.classpath` (Eclipse ayarları) ve `lib/` (SQLite sürücüsü, Gson)
- Tablolar (bölüm 1.2) ve örnek veri (bölüm 1.4): `Db.java` içinde `SCHEMA_SQL` ve `SAMPLE_DATA_SQL`
- `Db.java`: `connect()` ve `init()` (tabloları oluşturur, veritabanı boşsa örnek veriyi yükler). Veritabanı yolu `-Dstation.db=...` ile değişir; sıfırlamak için `station.db` silinir.
- `CashierApp.java`: üstte `TankWarningBar`, altta sekmeler: `LiveView`, `PriceView`, `ShopView`, `PlateView`, `TankView`, `ReportView`
- Bu 7 sınıfın **boş hâli** (her biri `extends JPanel`). Böylece kasa programı ilk günden açılır.

```
src/station/common/  Db.java                     (ortak)
src/station/app/     CashierApp.java             (ortak)
src/station/pump/    pompa programı              (AlperenSen1)
src/station/tank/    TankView, TankWarningBar    (AlperenSen1)
src/station/report/  ReportView                  (AlperenSen1)
src/station/live/    LiveView, sunucu            (Ayberk330)
src/station/price/   PriceView                   (Ayberk330)
src/station/shop/    ShopView, indirim hesabı    (Melih-Kabukcu)
src/station/plate/   PlateView                   (Melih-Kabukcu)
```

Testler `test/station/` altında aynı paket sahipliğiyle durur. Herkes kendi dalında çalışır; `main`'e yalnızca bütün JUnit testleri geçen kod birleştirilir.

Eclipse'te:

- **Projeyi açma:** File → Import → General → Existing Projects into Workspace → depo klasörünü seç → Finish
- **Kasa programı:** `CashierApp.java` → sağ tık → Run As → Java Application
- **Testler:** `test` klasörü → sağ tık → Run As → JUnit Test

## 1. Ortak Sözleşme

### 1.1 Genel kurallar
- Para **kuruş**, yakıt **mililitre** olarak tam sayı tutulur. (45,50 TL = `4550`, 40 L = `40000`)
- Yakıt: `GASOLINE95`, `DIESEL`, `LPG`. Ödeme: `CASH`, `CARD`.
- Plaka boşluksuz ve büyük harf: `34ABC123` (`toUpperCase(Locale.ROOT)`).
- Veritabanına sadece kasa programı erişir; pompalar erişmez.
- Hiçbir sınıfın adı `Main` olmaz (hoca kuralı). Giriş sınıfları: `CashierApp` (kasa), `PumpApp` (pompa).
- Dosya adı, içindeki `public` sınıfın adıyla birebir aynı olmalı (`Db.java` ↔ `public class Db`); yoksa Eclipse çalıştırmaz.
- Arayüz **Java Swing** ile elle yazılır. **JavaFX kullanılmaz**, designer kullanımı sınırlı tutulur.
- Ekranlar veriyi butonla veya 2 saniyede bir (`javax.swing.Timer`) yeniler.

### 1.2 Veritabanı (`Db.java` → `SCHEMA_SQL`)

```sql
CREATE TABLE IF NOT EXISTS fuel_price (
  fuel TEXT PRIMARY KEY,
  price_kurus INTEGER NOT NULL CHECK (price_kurus > 0));
CREATE TABLE IF NOT EXISTS tank (
  fuel TEXT PRIMARY KEY,
  capacity_ml INTEGER NOT NULL,
  limit_ml INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS tank_delivery (
  id INTEGER PRIMARY KEY,
  fuel TEXT NOT NULL REFERENCES tank(fuel),
  ml INTEGER NOT NULL CHECK (ml > 0),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS fuel_sale (
  id INTEGER PRIMARY KEY,
  pump INTEGER NOT NULL CHECK (pump BETWEEN 1 AND 6),
  plate TEXT NOT NULL,
  fuel TEXT NOT NULL REFERENCES tank(fuel),
  ml INTEGER NOT NULL CHECK (ml >= 0),
  price_kurus INTEGER NOT NULL,
  amount_kurus INTEGER NOT NULL,
  payment TEXT CHECK (payment IN ('CASH','CARD')),   -- NULL = ödeme bekliyor
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS product (
  id INTEGER PRIMARY KEY,
  name TEXT NOT NULL UNIQUE,
  price_kurus INTEGER NOT NULL CHECK (price_kurus > 0),
  stock INTEGER NOT NULL CHECK (stock >= 0),
  min_stock INTEGER NOT NULL CHECK (min_stock >= 0));
CREATE TABLE IF NOT EXISTS shop_sale (
  id INTEGER PRIMARY KEY,
  plate TEXT,
  total_kurus INTEGER NOT NULL,
  discount_kurus INTEGER NOT NULL DEFAULT 0,
  payment TEXT CHECK (payment IN ('CASH','CARD')),   -- NULL = tamamı indirimle ödendi
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS shop_sale_item (
  sale_id INTEGER NOT NULL REFERENCES shop_sale(id),
  product_id INTEGER NOT NULL REFERENCES product(id),
  qty INTEGER NOT NULL CHECK (qty > 0),
  price_kurus INTEGER NOT NULL);
```

Tank seviyesi ve indirim bakiyesi **saklanmaz, hesaplanır**:
- Tank seviyesi = toplam `tank_delivery.ml` − toplam `fuel_sale.ml`

### 1.3 TCP mesajları (`localhost:5000`, her satır bir JSON)

| Yön | Mesaj | Ne zaman |
|---|---|---|
| Pompa → Kasa | `{"type":"HELLO","pump":1}` | Bağlanınca |
| Pompa → Kasa | `{"type":"PRICE_REQUEST","pump":1,"fuel":"DIESEL"}` | Dolumdan hemen önce |
| Kasa → Pompa | `{"type":"PRICE","fuel":"DIESEL","priceKurus":4600}` | İsteğe cevap |
| Pompa → Kasa | `{"type":"START","pump":1,"plate":"34ABC123","fuel":"DIESEL","priceKurus":4600,"mode":"LITERS","target":40000}` | Dolum başlarken |
| Pompa → Kasa | `{"type":"PROGRESS","pump":1,"ml":500,"amountKurus":2300}` | Her 200 ms |
| Pompa → Kasa | `{"type":"DONE","pump":1,"ml":40000,"amountKurus":184000}` | Dolum bitince |
| Pompa → Kasa | `{"type":"FAULT","pump":1}` / `{"type":"FIXED","pump":1}` | Arıza / onarım |
| Kasa → Pompa | `{"type":"UNLOCK"}` | Pompa yeni dolum yapabilir |

- `mode`: `LITERS` (target = ml), `AMOUNT` (target = kuruş), `FULL` (target = 0).
- Pompa `HELLO` ve `DONE` sonrasında **kilitlidir**; `UNLOCK` gelmeden dolum başlatamaz.
- Kasa `UNLOCK`'u şu durumlarda yollar: `HELLO` geldi ve o pompada ödenmemiş satış yok; veya ödeme alındı.
- Dolum sırasında arıza olursa pompa önce `DONE`, sonra `FAULT` yollar.

### 1.4 Örnek veri (`Db.java` → `SAMPLE_DATA_SQL`)
Herkes başkasını beklemeden bununla test eder:
- 3 yakıt fiyatı; 3 tank, her birine 10.000 L açılış dolumu
- 5 ürün (biri eşik altında)
- `34ABC123`: bu ay ödenmiş toplam 250 L, geçen ay 100 L
- Pompa 2'de `06XYZ06` için ödenmemiş 40 L satış
- 1 market satışı (indirimsiz)

---

## 2. AlperenSen1 – Pompa Programı, Tanklar, Rapor

**Bağımsız test:** Pompa için testte küçük bir sahte kasa sunucusu yaz. Tank ve rapor için örnek veriyi kullan.

1. **Pompa programı:** `PumpApp` pompa numarasını (1–6) argüman alır, kasaya bağlanır, `HELLO` yollar. Bağlantı yoksa veya koparsa dolumu durdurur ve 2 saniyede bir yeniden dener.
2. **Konsol girişi:** Plaka, yakıt türü, mod (TL / litre / full) sorulur. Geçersiz girişte tekrar sorulur. Arıza ve onarım komutları ekle.
3. **Dolum simülasyonu:** Fiyatı iste ve dolum boyunca sabit tut. `START`, her 200 ms `PROGRESS`, sonunda `DONE` yolla. Hedefli modda tam hedefte dur. Full modda 30–60 L arası rastgele bir depo dolunca dur. Tutar = `ml × fiyat / 1000` (yuvarlanır); TL modunda son tutar tam hedefe eşit olur.
4. **Tank ekranı (`TankView`):** 3 tankın seviyesini göster. Tanker dolumu kaydet; 0, negatif veya kapasiteyi aşan miktarı reddet.
5. **Tank uyarısı (`TankWarningBar`):** Seviye limitin altındaysa kırmızı uyarı göster, 2 saniyede bir yenile.
6. **Günlük rapor (`ReportView`):** Seçilen gün için yakıt türüne göre satılan litre, yakıt cirosu (nakit/kart), market cirosu (toplam − indirim), kullanılan indirim, güncel ürün stoğu, tankta gelen / satılan / gün sonu kalan. Cirolara yalnızca ödenmiş satışlar, litreye tüm satışlar girer.
7. **Testler:** Hedefli dolum hesabı, mesaj sırası, tank seviyesi, rapor toplamları.

**Bitti sayılır:** 6 pompa ayrı terminalde sahte sunucuya bağlanıp dolum yapıyor; tank ve rapor ekranları örnek veriyle doğru.

Eclipse'te çalıştırma: `PumpApp.java` → Run As → Run Configurations → Arguments → Program arguments alanına pompa numarasını (`1`–`6`) yaz.

## 3. Ayberk330 – Kasa Sunucusu, Canlı Ekran, Ödeme, Fiyat

**Bağımsız test:** Testte sahte pompa yaz (sokete yukarıdaki JSON satırlarını yollayan küçük bir sınıf).

1. **TCP sunucusu:** Port 5000'i arka planda dinle. **Her pompa için ayrı thread.** Bozuk veya geçersiz mesaj kaydedilip yok sayılır; sunucu çökmez.
2. **Pompa durumu:** Boşta, dolum, ödeme bekliyor, servis dışı (`FAULT`), çevrimdışı (bağlantı yok). Bir pompanın kopması diğerlerini etkilemez.
3. **Canlı ekran (`LiveView`):** 6 satır: durum, plaka, yakıt, anlık litre ve tutar. Hedefli modda yüzde ve ilerleme çubuğu; full modda çubuk yok. Ekran yalnızca Swing event thread'inde (`SwingUtilities.invokeLater`) güncellenir.
4. **Satış kaydı:** `DONE` gelince `fuel_sale`'e `payment = NULL` ile ekle. Dolum sırasında bağlantı koparsa son `PROGRESS` değerleriyle kaydet.
5. **Ödeme:** Satıra Nakit / Kart butonu koy, satışı güncelle, `UNLOCK` yolla. Aynı satış iki kez ödenemez. Pompa çevrimdışıyken de ödeme alınabilir. Program yeniden açılınca ödenmemiş satışlar geri gelir.
6. **Fiyat ekranı (`PriceView`):** 3 yakıtın fiyatını güncelle. `PRICE_REQUEST`'e veritabanındaki güncel fiyatla cevap ver. Süren dolumun fiyatı değişmez.
7. **Testler:** Mesaj → durum geçişleri, satış kaydı, ödeme, kopan bağlantı.

**Bitti sayılır:** 6 sahte pompa aynı anda dolum yaparken ekran donmuyor; ödemeler veritabanında doğru.

## 4. Melih-Kabukcu – Market, Plaka Takibi, İndirim

**Bağımsız test:** Örnek verideki yakıt satışlarını kullan; pompa veya sunucu gerekmez.

1. **Ürün yönetimi (`ShopView`):** Ürün ekle ve düzenle (ad, fiyat, eşik). Geçersiz değerleri reddet.
2. **Stok:** Stok girişi yap. Eşiğin altındaki ürünleri uyarıyla göster.
3. **Sepet:** Ürün ekle / çıkar, adet ve toplam göster. Stoktan fazlası satılamaz.
4. **İndirim hesabı:**
   - Kazanılan (kuruş) = (plakanın bu ayki **ödenmiş** toplam ml'si `/ 100000`) `× 100000` (tam sayı bölmesi; her tam 100 L = 1000 TL)
   - Bakiye = kazanılan − bu ay o plakanın kullandığı `discount_kurus`
   - Artan litre ay içinde birikir; yeni ayda her şey sıfırdan başlar.
5. **Satışı tamamlama:** Plaka girilirse bakiyeden `min(bakiye, sepet toplamı)` düş; kalanı nakit / kart al. Satış, kalemler ve stok düşümü **tek transaction** olur.
6. **Plaka sorgu (`PlateView`):** Bu ayki toplam litre, kullanılan indirim, kalan bakiye.
7. **Testler:** `34ABC123` → bakiye 2000 TL; 50 L daha ödenince +1000 TL; geçen ay sayılmıyor; ödenmemiş satış sayılmıyor; yetersiz stokta hiçbir kayıt oluşmuyor.

**Bitti sayılır:** Örnek veriyle indirimli ve indirimsiz satış yapılabiliyor; stok ve bakiye doğru.

---

## 5. Son Birleştirme (üçü birlikte)

Dallar `main`'e birleştirilir; ek bağlantı kodu gerekmez. Kasa + 6 pompa açılıp şunlar denenir:

- [ ] Dolum → ödeme → pompa tekrar boşta
- [ ] Dolum sırasında fiyat değişince eski fiyat geçerli
- [ ] 100 L ödenince markette 1000 TL indirim
- [ ] Tank seviyesi düşüyor, limit altında uyarı çıkıyor
- [ ] Bir pompa kapatılınca "çevrimdışı", diğerleri çalışıyor
- [ ] Günlük rapor yapılan satışlarla tutuyor

## 6. Bilinen Sınırlar

- **Yakıt kaybı tespiti test edilemez.** Tankta kalan yakıt `gelen − satılan` olarak hesaplanır ve sistemde fiziksel tank ölçümü girişi yoktur. Kayıp ancak rapordaki kalan miktar, elle yapılan ölçümle program dışında karşılaştırılarak fark edilebilir.
- **Kasa** programı dolum sırasında kapanırsa o dolum kaydedilmez.
