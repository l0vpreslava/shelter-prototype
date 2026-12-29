# Deterministic playtest

Developer smoke test of the production model, not a laboratory report or proof of game balance. From the `game` directory, after compiling `core`:

```sh
mkdir -p /tmp/shelter-playtest/classes
javac -cp core/build/classes/java/main -d /tmp/shelter-playtest/classes tools/playtest/Playtest.java
java -cp core/build/classes/java/main:/tmp/shelter-playtest/classes org.l0vpre.shelter.Playtest 1
```

The first argument is the trait seed; the supply seed is that value plus 10000 and critical-hit seed is that value plus 20000. `minimal` keeps only the starting pistol, uses neither refreshes nor Pulse, and chooses the lowest-priority mandatory trait. `no-pulse` runs the normal inventory strategy without Pulse.

The standard strategy spends expansion points near the starting area, places finds in available cells, merges when necessary, and chooses damage and reload traits. It performs at most one refresh per shop, consuming free refreshes first and paying only when it holds at least twice the price. Placement search corresponds to legal manual drags; no weapons, qualities, HP, gold, or cells are granted by the script. Results report HP, level, kills, free and paid refreshes, and gold earned, spent and remaining. This simple policy does not prove general game balance.

See `BALANCE.md` for the latest preliminary five-seed results and assumptions. Re-run after model changes.
