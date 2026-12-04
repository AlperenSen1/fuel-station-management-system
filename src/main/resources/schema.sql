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
