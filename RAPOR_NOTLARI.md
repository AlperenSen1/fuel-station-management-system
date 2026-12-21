# Rapor Notları

## SQL moved from `.sql` files into `Db.java`

**Change.** The table definitions and the sample data were in `schema.sql` and `seed.sql` under `src/main/resources`. They are now two Java text blocks in `station/common/Db.java`: `SCHEMA_SQL` and `SAMPLE_DATA_SQL`. Both `.sql` files were removed.

**Reason.** The submission guidelines require the zip file to contain only Java files. The `.sql` files would have been left out, and since the program reads them at startup, it could not have run from the submitted sources.

**Effect.** The program still runs the same SQL through JDBC, and the database structure and sample data are unchanged. Only the SQL comments were translated into English. All 60 JUnit tests passed after the change.

**Trade-off.** Changing a table or the sample data now requires recompiling the program.

## Limitation: no "Full" fill mode

**Not done.** The proposal included a "Full" mode that fills until the vehicle's tank is full. It was removed; a fill is started only with a target in liters or in TL.

**Reason.** At a real pump a sensor detects that the vehicle's fuel tank is full and stops the flow. This environment has no vehicle or sensor, and we could not imitate that behaviour.

## Limitation: no "out of service" pump state from the pump program

**Not done.** The proposal listed "out of service" as a pump status. The pump program has no command to report a fault or a repair, so a pump never appears as out of service. A pump that is closed or disconnected is shown as offline.

## Limitation: two pumps can draw the same remaining fuel

**Not handled.** The tank level drops only when a fill is finished. If two pumps ask for the last fuel in the same tank at the same time, both are allowed to fill, and the calculated level can fall below zero.

**Reason.** Preventing it would require reserving fuel for each fill in progress, which we did not implement.

## Limitation: a shop sale can fail when the database is busy

**Not handled.** The database connection is opened the way it was shown in the course, without extra settings. If a shop sale is made at the same moment a pump fill is being saved, the shop sale can rarely fail with a "database is busy" error. Pressing the button again succeeds, and no wrong data is written.

## Running the tests

Close the cashier program before running the tests. `PumpAppTest` listens on port 5000, the same port as the cashier program, so it cannot run while the cashier is open.

## How to set up and run the project

The submission contains only Java files. Two libraries are needed and must be added by hand:

- `sqlite-jdbc-3.49.1.0.jar`: the driver that lets Java use the SQLite database.
- `gson-2.13.1.jar`: reads and writes the JSON messages between the pumps and the cashier.

JUnit 5, which comes with Eclipse, is needed for the tests.

Java 17 or newer is required.

Steps in Eclipse:

1. Create a new Java project and untick "Create module-info.java file". The project uses no modules; with that file the libraries would not be found without extra entries.
2. Copy the `station` folder under `src` into the project's `src`.
3. Create a source folder named `test` and copy the `station` folder under `test` into it.
4. Add the two jar files with Build Path, Add External Archives.
5. Add JUnit with Build Path, Add Libraries, and choose the version JUnit 5 (not JUnit 4 or 6).
6. Run `station.app.CashierApp`. To start a pump, run `station.pump.PumpApp` with the pump number (1-6) as the program argument.

## User manual

The same text is shown in the Help tab of the program.

- Pumps: watch the fills and take payment with Cash or Card.
- Prices: type a new price and press Update.
- Shop: add products to the basket, enter a plate to use the discount.
- Plate: search a plate to see its liters and discount balance.
- Tanks: enter a tanker delivery and press Save delivery.
- Report: choose a day and press Show report.
- Start a pump: run PumpApp with the pump number (1-6).

## Sample data

When the program is started for the first time, it creates the database `station.db` and fills it with sample data: three fuel prices, three tanks with 10000 L each, five products, a few fuel sales of the current day and one unpaid sale on pump 2. This is why the report, the tanks and the plate query already show values before any sale is made. To start with an empty history, delete `station.db`; the sample data is loaded again on the next start.
