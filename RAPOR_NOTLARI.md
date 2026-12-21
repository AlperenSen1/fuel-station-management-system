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
