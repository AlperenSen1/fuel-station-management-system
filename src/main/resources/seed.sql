INSERT INTO fuel_price (fuel, price_kurus) VALUES
  ('GASOLINE95', 4500), ('DIESEL', 4600), ('LPG', 2500);

INSERT INTO tank (fuel, capacity_ml, limit_ml) VALUES
  ('GASOLINE95', 20000000, 2000000),
  ('DIESEL',     20000000, 2000000),
  ('LPG',        20000000, 2000000);

-- Açılış dolumu tüm satışlardan önce tarihlenir.
INSERT INTO tank_delivery (fuel, ml, created_at) VALUES
  ('GASOLINE95', 10000000, datetime('now','localtime','start of month','-1 month')),
  ('DIESEL',     10000000, datetime('now','localtime','start of month','-1 month')),
  ('LPG',        10000000, datetime('now','localtime','start of month','-1 month'));

-- 34ABC123: bu ay ödenmiş 250 L (indirim bakiyesi 2000 TL), geçen ay 100 L.
INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus, payment, created_at) VALUES
  (1, '34ABC123', 'DIESEL', 150000, 4600, 690000, 'CASH', datetime('now','localtime')),
  (3, '34ABC123', 'DIESEL', 100000, 4600, 460000, 'CARD', datetime('now','localtime')),
  (1, '34ABC123', 'DIESEL', 100000, 4600, 460000, 'CASH', datetime('now','localtime','start of month','-1 day'));

-- Pompa 2: ödeme bekleyen satış.
INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus) VALUES
  (2, '06XYZ06', 'GASOLINE95', 40000, 4500, 180000);

INSERT INTO product (id, name, price_kurus, stock, min_stock) VALUES
  (1, 'Su 0,5 L',        1000, 100, 20),
  (2, 'Kola 1 L',        4500,  40, 10),
  (3, 'Çikolata',        2500,  60, 15),
  (4, 'Cam Suyu 3 L',   12000,  25,  5),
  (5, 'Motor Yağı 1 L', 45000,   3,  5);  -- eşik altında

-- İndirimsiz market satışı.
INSERT INTO shop_sale (id, total_kurus, payment) VALUES (1, 4500, 'CASH');
INSERT INTO shop_sale_item (sale_id, product_id, qty, price_kurus) VALUES
  (1, 1, 2, 1000), (1, 3, 1, 2500);
