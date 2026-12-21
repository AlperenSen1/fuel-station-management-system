# Rapor Notları

## SQL moved from `.sql` files into `Db.java`

**Change.** The table definitions and the sample data were in `schema.sql` and `seed.sql` under `src/main/resources`. They are now two Java text blocks in `station/common/Db.java`: `SCHEMA_SQL` and `SAMPLE_DATA_SQL`. Both `.sql` files were removed.

**Reason.** The submission guidelines require the zip file to contain only Java files. The `.sql` files would have been left out, and since the program reads them at startup, it could not have run from the submitted sources.

**Effect.** The program still runs the same SQL through JDBC, and the database structure and sample data are unchanged. Only the SQL comments were translated into English. All 60 JUnit tests passed after the change.

**Trade-off.** Changing a table or the sample data now requires recompiling the program.

## Limitation: no "Full" fill mode

**Not done.** The proposal included a "Full" mode that fills until the vehicle's tank is full. It was removed; a fill is started only with a target in liters or in TL.

**Reason.** At a real pump a sensor detects that the vehicle's fuel tank is full and stops the flow. This environment has no vehicle or sensor, and we could not imitate that behaviour.
