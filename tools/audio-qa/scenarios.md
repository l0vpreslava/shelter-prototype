# AUDIO-09 scenario matrix (executor C)

Status: 07.12.2026. A/B ACK received and both are implementing; the model
contract is frozen in `design/audio/contract.md`, the audio backend API is in
its lower section. Test sources now exist in
`core/src/test/java/org/l0vpre/shelter/QaAudio*Test.java` but are deliberately
not compiled until A/B production types are present. No production assumption
below is a claim that audio is integrated. Current-code facts were read from
the working tree at commit `349a045` plus the user's uncommitted changes.

Rules for the eventual tests:

- New files only: `core/src/test/java/org/l0vpre/shelter/QaAudio*Test.java`.
  Do not edit existing tests or production code.
- A test must fail on a real multiplicity/lifecycle/RNG defect, not on a
  guessed private field. Exact class/method names are filled in only after the
  A/B contract is frozen.
- Every test that uses a prepared model state is a fixture, not a normal
  playthrough. This is stated in the test name or comment where relevant.
- Technical playback is not a listening test; no test claims the mix sounds
  good.

## Existing model entry points (facts)

| Area | Current entry point | Relevant existing fact |
|---|---|---|
| Start run | `GameSession.start()` | state `EXPANDING`, 12 expansion points |
| Start wave | `GameSession.startWave()` | false without weapon or above 16 weapons |
| Simulate | `GameSession.update(delta, spawnY)` | fixed 1/60 steps multiplied by speed |
| Shot | `Battle.update` -> `definition.getAttack().attack(...)` | `shotSequence++` once per actual attack; `ShotEffect` is recreated when aged and must not drive sound |
| Machine gun | `Battle` burst maps | initial shot + 3 pending shots, 0.12 s apart; 4 real shots per trigger |
| Shotgun | `ConeAttack` | one trigger damages every enemy in the cone; sound must stay one per volley |
| Grenade/launcher | `AreaAttack` + `applyExplosionStatus` | one projectile damages all enemies in radius; one explosion sound per projectile |
| Death | `Battle.removeDeadEnemies()` | iterates and rewards each enemy exactly once |
| Barricade hit | `Enemy.attack(...)` -> `barricade.takeDamage(...)` | can deal several attack ticks in one large update |
| Barricade destroy | `Barricade.takeDamage` reaches 0 | `Battle.isGameOver()` |
| Toolbox | `Battle.update` every 30 s -> `barricade.heal(...)` | `Barricade.heal` clamps at max and does nothing at 0 HP |
| Pulse | `GameSession.useAbility()` -> `Battle.pulse()` | false on cooldown; cooldown 15 s; ability may kill enemies |
| Merge | `Inventory.merge(source, target)` | target quality + 1, max 4; false for incompatible pair |
| Drop | `Inventory.drop(...)` | false for invalid/full; `canDrop` must stay silent |
| Refresh | `GameSession.refreshFinds()` | free first 3; paid only if `spendGold` succeeds |
| Expansion | `ExpansionController.toggle/reset/confirm` | toggle false when confirmed/out of points |
| Trait | `GameSession.selectTrait/confirmTrait` | confirm applies offer and moves to next choice |
| Result | `GameSession.finishRun(...)` (private) via update/ability | `RunResult` created once, state `VICTORY`/`GAME_OVER` |
| Pause | `GameSession.pause()/resume()` | update does nothing while paused |
| Restart | `GameSession.start()` | new `Barricade`, `Battle`, `Inventory`, result null |
| RNG | constructor `(traitRandom, supplyRandom, criticalRandom)` | same seeds must reproduce model state |

## A. Model event multiplicity (fake recording sink)

Setup shared by the group: seeded session, `TestFixtures.confirmExpansion`,
directly place one or more catalog weapons into the opened backpack (legal
fixture placement, no granted HP/gold), `startWave()`, add enemies through
`Battle.addEnemy`, then `update` in 1/60 steps unless written otherwise.

| ID | Fixture | Expected observable |
|---|---|---|
| A1 | Pistol or assault rifle, one enemy in range, one update | exactly 1 shot event; weapon id matches; no event from `canDrop`/getters |
| A2 | Machine gun, one enemy in range, simulate until burst ends | exactly 4 shot events (one per real bullet), no fifth on later idle updates |
| A3 | Shotgun, 3 enemies inside the cone | exactly 1 shotgun shot event, even though all 3 take damage |
| A4 | Grenade or grenade launcher, 5 enemies in blast radius, all survive | exactly 1 shot event and 1 explosion event; not 5 explosions |
| A5 | Same AoE fixture with enemies killed by the blast | one explosion + one death per killed enemy; each death exactly once |
| A6 | Sniper/laser piercing 2 enemies, both killed | one shot event; one death per enemy; no second shot from the visual effect |
| A7 | Enemy killed by direct damage, then further updates | one death event total; no duplicate after `ShotEffect` ages out |
| A8 | Boss wave spawn fixture (wave 10) | exactly 1 boss-arrive event when boss is actually added; not on ordinary enemies |
| A9 | Boss killed by any source | exactly 1 boss death event |
| A10 | Barricade takes 1 hit, then 0 HP | exactly 1 hit event per real `takeDamage` that reduces HP and 1 destroy event at first 0; no hit/destroy events while HP already 0 |
| A11 | Toolbox in backpack, HP below max, 30 s simulated | heal event only when the healed amount is > 0; no event at full HP; no event per installed toolbox in the same tick |
| A12 | Pulse available, enemies in range | exactly 1 pulse-cast event; no event on a second call during cooldown |
| A13 | Pulse cooldown reaches 0 | exactly 1 pulse-ready transition event; not repeated while remaining at 0 |
| A14 | Merge grey+grey, then blue+blue, then purple+purple | one merge event per successful operation, carrying result quality 2/3/4 and the correct merge sound family; failed merge emits no merge event |
| A15 | Successful place/pick/drop; failed drop/full finds/weapon limit | success event only when state changed; at most one denied event with a reason on failure; `canDrop`/`canMerge` alone silent |
| A16 | Free refresh, then paid refresh with enough gold | one refresh event per success; paid one additionally one gold-spend event, only after the debit; free one has no gold-spend |
| A17 | Paid refresh without enough gold | zero refresh and zero gold-spend events; at most one denied event with `INSUFFICIENT_GOLD` |
| A18 | Level-up and trait confirm | level-up event once per earned level/transition; trait-confirm event only after `confirmTrait()` succeeds; `selectTrait` alone is only a selection event if the contract says so |
| A19 | Expansion cell on/off, reset, confirm | one event per real toggle/reset/confirm; no event for a rejected toggle (already open/confirmed/no points) |
| A20 | Victory and defeat fixtures | exactly 1 result event per run with the correct outcome; no second result from later updates; ordinary wave completion does not emit a result event |
| A21 | Several weapons fire in the same `update` | all shot events are present in the deterministic order of the weapon iteration; count equals real attacks, not frames |
| A22 | 3x speed, 16 weapons, dense fight | number of shot/death/hit events matches the real simulation (counts scale with simulated time, not with drawn frames); no events from `draw` |

## B. Pause, restart, no stale queue

| ID | Scenario | Expected |
|---|---|---|
| B1 | Fire, do not let consumer process (if queue API), `pause()`, `resume()` | no old combat event is delivered after resume |
| B2 | Pause while an enemy is mid-attack/effect | no new combat events during pause; UI events still possible |
| B3 | Result screen, `start()` (Restart) | pending events cleared; new run starts from a clean event sequence |
| B4 | `menu()` from a fight, then `start()` | old events are not replayed |
| B5 | Two runs with the same seeds, one after another | second run's events do not contain objects from the first run |

If A chooses synchronous delivery, B1/B3 are "no queue exists"; the test then
asserts that `pause()`/`start()` do not throw and no event is emitted by those
calls themselves. The contract must state which model is used.

## C. RNG invariance

| ID | Scenario | Expected |
|---|---|---|
| C1 | Same trait/supply/critical seeds, same inputs, sink = recording vs sink = none | HP, gold, earned/spent, XP, level, kills, enemy positions/HP, cooldowns, trait offers and result are identical |
| C2 | Same as C1 over several waves / a scripted long run | identical final snapshot; event recording itself consumes no model RNG |
| C3 | Audio variant selection (B layer) | uses a separate `Random`; choosing a variant does not change crit, finds or traits |
| C4 | Disabled audio/`AudioManager` unavailable | model results identical to the recording-sink run; no exception |

The snapshot helper should include at least: state, wave, completed waves,
barricade HP/max, kills, gold, gold earned/spent, XP, level, weapon count,
per-enemy x/y/HP, per-weapon cooldown, current trait offers and result fields.

## D. Backend, music, settings (fake backend, no sound card)

Fake-backend observables (API is frozen in `design/audio/contract.md`): calls
with sound path/variant, music track and loop flag, volume/mute state, active
voice count, loaded/released resource count, error count, current track,
playback position or a monotonic counter.

| ID | Scenario | Expected |
|---|---|---|
| D1 | Stable MENU for many frames | music-menu started once; no restart per frame; only one main track |
| D2 | MENU -> EXPANDING/PREPARING -> PLAYING | preparation then battle-main; at most two tracks during crossfade; loop=true |
| D3 | PLAYING -> CHOOSING_TRAIT -> back | optional duck; no unnecessary track restart/reset |
| D4 | PLAYING -> defeat/victory result | one-shot result track with loop=false; battle track stopped/faded; no loop |
| D5 | Wave completes normally (not run end) | no victory music; wave-complete SFX only |
| D6 | Restart from result | result music fades/stop; new run's menu/preparation track starts cleanly; no double player |
| D7 | Pause/resume and background/resume | music pauses/ducks; on resume only the allowed current track, same position; no double player; no old shots |
| D8 | 1x/2x/3x | no pitch/rate change calls; voice cap adapts; no triple loudness |
| D9 | Missing sound/music, corrupt file, backend load throws | no crash; one-time error per resource; game continues; no error flood |
| D10 | No audio device/backend unavailable | silent mode; model still runs; `dispose()` safe |
| D11 | Mute on/off, volume min/max/out-of-range | clamp to legal range; muted => no backend play; unmute restores without restarting model |
| D12 | Corrupt/invalid saved settings | safe defaults, no exception; bestScore untouched |
| D13 | Settings change | flush only on confirmed change, not every frame; a throwing `flush()` does not crash and does not lose the in-memory value |
| D14 | Voice limit/priority | cap respected; barricade/Pulse/boss prioritized; repeated low-priority SFX suppressed within the agreed window |
| D15 | `dispose()` twice and after load failures | every successfully loaded resource released exactly once; idempotent; music stopped |
| D16 | Catalog coverage | 10 weapon families, 3 merge families, 5 main music states resolve to existing provided files; missing entries reported, not silently claimed |

## D2. UI controls (B integration)

- Two audio buttons only: Music at world x 16..156, SFX at x 164..304,
  world y `worldHeight - 68 .. worldHeight - 16` (892..944 at 960 height;
  touch centers 86,918 and 234,918). They are
  active in MENU and PAUSED.
- Each press cycles that channel; **volume 0 is the per-channel off state**.
  There is no separate global mute button in the UI; `AudioSettings.isMuted`
  remains a persisted setting/back-end state, not a third button.
- A click must persist through `shelter-prototype-audio` Preferences and must
  not touch `bestScore`; the desktop harness uses a private `-Duser.home`.
- Real input callbacks are used for Play, Escape pause/continue, Restart and
  both audio buttons; model fixture actions remain labelled separately.

## E. Desktop and packaging (C, after integration)

- Real GL window (not mock) with the real LWJGL/OpenAL backend; fixtures
  explicitly labelled in output: `menu`, `Expand`, `Shop`, `combat`, `trait`,
  `result`, `Restart`, `16weapons3x`, `lifecycle`.
- Check `Gdx.audio` is the real OpenAL implementation, an audio device is
  opened, assets load from `assets/audio`, and no exception is logged.
- Take screenshots per fixture where useful; a screenshot proves rendering,
  not sound.
- Standalone JAR outside the project tree: build `:lwjgl3:desktopJar`,
  copy to `/tmp/opencode/...`, run from a different cwd with no `assets`
  directory nearby, verify audio files are inside the JAR and the game starts.
- Android: only `:android:compileDebugJavaWithJavac`; never assemble/install/
  adb. Report "Android compiles" separately from "sound heard on a device".
