# Deterministic playtest

Developer smoke test of the production model, not a laboratory report or proof of game balance. From the `game` directory, after compiling `core`:

```sh
mkdir -p /tmp/shelter-playtest/classes
javac -cp core/build/classes/java/main -d /tmp/shelter-playtest/classes tools/playtest/Playtest.java
java -cp core/build/classes/java/main:/tmp/shelter-playtest/classes org.l0vpre.shelter.Playtest 1
```

The first argument is the trait seed; the supply seed is that value plus 10000 (thus `1` means trait seed 1 and supply seed 10001). Add `no-pulse` to disable Pulse, or `minimal` to keep only the starting pistol and disable Pulse.

The standard strategy spends expansion points near the starting area, places finds in available cells, merges when necessary, spends the three refreshes, and chooses damage and reload traits. Its placement search corresponds to a legal manual drag, not a short tap, which may merge first. No weapons, qualities, HP, or open cells are granted by the script.

In the current temporary balance, trait seeds 1–5 with supply seeds 10001–10005 all reached victory on wave 99 with 100 barricade HP, around 1399–1402 seconds of simulated play. Seeds 1–3 also won with 100 HP without Pulse. The intentionally restricted `1 minimal` control lost on wave 20 after 431.63 seconds. These runs suggest a well-filled inventory can make the current temporary balance undemanding; they do not establish balance for all players.
