package org.l0vpre.shelter;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GameSession {
    public enum State { MENU, PLAYING, PAUSED, EXPANDING, CHOOSING_TRAIT, PREPARING, GAME_OVER, VICTORY }

    private State state = State.MENU;
    private State pausedFromState;
    private boolean supplyPending;
    private boolean expansionDue;
    private Barricade barricade;
    private Battle battle;
    private WaveController wave;
    private Inventory inventory;
    private SupplyController supply;
    private ExpansionController expansion;
    private float abilityCooldown;
    private int refreshesRemaining;
    private int paidRefreshes;
    private final Random criticalRandom;
    private int currentWave;
    private int completedWaves;
    private int speed = 1;
    private double accumulatedTime;
    private float lastSimulatedDelta;
    private static final double SIMULATION_STEP = 1.0 / 60;
    private RunProgress progress;
    private RunResult result;
    private State afterChoices;
    private int traitLevel;
    private int selectedTrait = -1;
    private boolean initialExpansion;
    private final TraitGenerator traitGenerator;
    private final Random supplyRandom;
    private List<TraitOffer> traitOffers = Collections.emptyList();
    private GameEventSink eventSink = GameEventSink.NONE;

    public GameSession() {
        this(new Random(), new Random(), new Random());
    }

    public GameSession(Random traitRandom, Random supplyRandom) {
        this(traitRandom, supplyRandom, new Random());
    }

    public GameSession(Random traitRandom, Random supplyRandom, Random criticalRandom) {
        this.criticalRandom = criticalRandom;
        this.traitGenerator = new TraitGenerator(traitRandom);
        this.supplyRandom = supplyRandom;
    }

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
        if (barricade != null) {
            barricade.setEventSink(eventSink);
        }
        if (battle != null) {
            battle.setEventSink(eventSink);
        }
        if (inventory != null) {
            inventory.setEventSink(eventSink);
        }
        if (expansion != null) {
            expansion.setEventSink(eventSink);
        }
        if (progress != null) {
            progress.setEventSink(eventSink);
        }
    }

    private void emit(GameEvent event) {
        eventSink.emit(event);
    }

    public State getState() {
        return state;
    }

    public int getSpeed() {
        return speed;
    }

    public void cycleSpeed() {
        if (state != State.MENU && state != State.GAME_OVER && state != State.VICTORY) {
            speed = speed % 3 + 1;
        }
    }

    public float getLastSimulatedDelta() {
        return lastSimulatedDelta;
    }

    public RunResult getResult() {
        return result;
    }

    public RunProgress getProgress() {
        return progress;
    }

    public int getTraitLevel() {
        return traitLevel;
    }

    public List<TraitOffer> getTraitOffers() {
        return traitOffers;
    }

    public int getSelectedTrait() {
        return selectedTrait;
    }

    public boolean selectTrait(int index) {
        if (state != State.CHOOSING_TRAIT || index < 0 || index >= traitOffers.size()) {
            return false;
        }
        if (index == selectedTrait) {
            return true;
        }
        selectedTrait = index;
        TraitOffer offer = traitOffers.get(index);
        emit(GameEvent.of(GameEvent.Type.TRAIT_SELECT, offer.title(), offer.rarity().ordinal()));
        return true;
    }

    public boolean confirmTrait() {
        if (state != State.CHOOSING_TRAIT || selectedTrait < 0) {
            return false;
        }
        TraitOffer offer = traitOffers.get(selectedTrait);
        battle.applyTrait(offer);
        selectedTrait = -1;
        emit(GameEvent.of(GameEvent.Type.TRAIT_CONFIRM, offer.title(), offer.rarity().ordinal()));
        nextChoice();
        return true;
    }

    public int getExpansionWave() {
        return initialExpansion ? 1 : currentWave + 1;
    }

    private void nextChoice() {
        if (progress.hasPendingLevel()) {
            traitLevel = progress.takePendingLevel();
            traitOffers = traitGenerator.generate(PrototypeBalance.TRAIT_OFFER_COUNT, currentWave);
            selectedTrait = -1;
            state = State.CHOOSING_TRAIT;
        } else if (supplyPending) {
            advanceToSupply();
        } else {
            state = afterChoices;
        }
    }

    private void showPendingChoices() {
        if (progress.hasPendingLevel()) {
            afterChoices = state;
            nextChoice();
        } else if (supplyPending) {
            advanceToSupply();
        }
    }

    private void advanceToSupply() {
        if (expansionDue) {
            expansionDue = false;
            int closed = 0;
            for (int row = 0; row < Backpack.SIZE; row++) {
                for (int column = 0; column < Backpack.SIZE; column++) {
                    if (!inventory.getBackpack().isOpen(row, column)) {
                        closed++;
                    }
                }
            }
            if (closed > 0) {
                expansion = new ExpansionController(inventory.getBackpack(), Math.min(6, closed));
                expansion.setEventSink(eventSink);
                initialExpansion = false;
                state = State.EXPANDING;
                return;
            }
        }
        enterSupply();
    }

    private void enterSupply() {
        supply = new SupplyController(supplyRandom);
        supply.addFinds(inventory);
        supplyPending = false;
        state = State.PREPARING;
    }

    public int getCurrentWave() {
        return currentWave;
    }

    public int getCompletedWaves() {
        return completedWaves;
    }

    public Barricade getBarricade() {
        return barricade;
    }

    public Battle getBattle() {
        return battle;
    }

    public WaveController getWave() {
        return wave;
    }

    public Backpack getBackpack() {
        return inventory.getBackpack();
    }

    public Inventory getInventory() {
        return inventory;
    }

    public ExpansionController getExpansion() {
        return expansion;
    }

    public boolean confirmExpansion() {
        if (state != State.EXPANDING || !expansion.confirm()) {
            return false;
        }
        if (initialExpansion) {
            supply = new SupplyController(supplyRandom);
            supply.addFinds(inventory);
            state = State.PREPARING;
        } else {
            nextChoice();
        }
        return true;
    }

    public SupplyController getSupply() {
        return supply;
    }

    public void start() {
        result = null;
        inventory = new Inventory();
        barricade = new Barricade(PrototypeBalance.BARRICADE_HP);
        progress = new RunProgress();
        battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, progress, criticalRandom);
        battle.setBackpack(inventory.getBackpack());
        supply = null;
        expansion = new ExpansionController(inventory.getBackpack(), 12);
        initialExpansion = true;
        selectedTrait = -1;
        traitLevel = 0;
        traitOffers = Collections.emptyList();
        wave = null;
        abilityCooldown = 0;
        refreshesRemaining = PrototypeBalance.FREE_REFRESHES;
        paidRefreshes = 0;
        currentWave = 0;
        completedWaves = 0;
        speed = 1;
        accumulatedTime = 0;
        lastSimulatedDelta = 0;
        supplyPending = false;
        expansionDue = false;
        pausedFromState = null;
        state = State.EXPANDING;
        inventory.setEventSink(eventSink);
        barricade.setEventSink(eventSink);
        progress.setEventSink(eventSink);
        battle.setEventSink(eventSink);
        expansion.setEventSink(eventSink);
        emit(GameEvent.of(GameEvent.Type.RUN_START));
    }

    public int getRefreshesRemaining() {
        return refreshesRemaining;
    }

    public int getRefreshCost() {
        return refreshesRemaining > 0 ? 0 : PrototypeBalance.refreshCost(paidRefreshes);
    }

    public int getPaidRefreshes() {
        return paidRefreshes;
    }

    public boolean refreshFinds() {
        if (state != State.PREPARING) {
            return false;
        }
        int cost = getRefreshCost();
        if (cost > 0 && !progress.spendGold(cost)) {
            return false;
        }
        inventory.discardFinds();
        supply.addFinds(inventory);
        if (refreshesRemaining > 0) {
            refreshesRemaining--;
        } else {
            paidRefreshes++;
        }
        emit(GameEvent.of(GameEvent.Type.REFRESH, "", cost));
        return true;
    }

    public boolean startWave() {
        if (state != State.PREPARING) {
            return false;
        }
        battle.setWeapons(inventory.getBackpack());
        if (battle.getWeaponCount() == 0 || battle.getWeaponCount() > Inventory.MAX_WEAPONS) {
            return false;
        }
        inventory.discardFinds();
        currentWave++;
        wave = new WaveController(battle, currentWave);
        state = State.PLAYING;
        emit(GameEvent.of(GameEvent.Type.WAVE_START, "", currentWave));
        return true;
    }

    public float getAbilityCooldown() {
        return abilityCooldown;
    }

    public boolean useAbility() {
        if (state != State.PLAYING || abilityCooldown > 0) {
            return false;
        }

        if (battle.isGameOver()) {
            finishRun(false);
            return false;
        }
        battle.pulse();
        abilityCooldown = 15;
        wave.checkComplete();
        if (battle.isGameOver()) {
            finishRun(false);
        } else {
            if (wave.isComplete()) {
                completeWave();
            }
            if (state != State.VICTORY) {
                showPendingChoices();
            }
        }
        if (state != State.PLAYING) {
            accumulatedTime = 0;
        }
        return true;
    }

    private void completeWave() {
        completedWaves++;
        emit(GameEvent.of(GameEvent.Type.WAVE_COMPLETE, "", completedWaves));
        if (completedWaves == PrototypeBalance.MAX_WAVE) {
            finishRun(true);
            return;
        }
        supplyPending = true;
        expansionDue = ExpansionController.isExpansionWave(currentWave + 1);
    }

    public void pause() {
        if (state == State.PLAYING || state == State.PREPARING
                || state == State.EXPANDING || state == State.CHOOSING_TRAIT) {
            pausedFromState = state;
            accumulatedTime = 0;
            state = State.PAUSED;
        }
    }

    public boolean resume() {
        if (state != State.PAUSED) {
            return false;
        }
        state = pausedFromState;
        pausedFromState = null;
        return true;
    }

    private void finishRun(boolean victory) {
        boolean firstResult = result == null;
        if (firstResult) {
            result = new RunResult(victory, currentWave, completedWaves, battle.getKills(), progress.getGold(),
                    progress.getGoldEarned(), progress.getGoldSpent());
        }
        state = victory ? State.VICTORY : State.GAME_OVER;
        if (firstResult) {
            emit(GameEvent.of(GameEvent.Type.RUN_END, "", victory ? 1 : 0));
        }
    }

    public void menu() {
        state = State.MENU;
    }

    public void update(float delta, float spawnY) {
        lastSimulatedDelta = 0;
        if (battle != null) {
            battle.setSpawnY(spawnY);
            battle.recalculateBarricade();
        }
        if (state != State.PLAYING || delta <= 0) {
            accumulatedTime = 0;
            return;
        }

        accumulatedTime += (double) delta * speed;
        while (accumulatedTime + 0.0000001 >= SIMULATION_STEP && state == State.PLAYING) {
            float step = (float) SIMULATION_STEP;
            accumulatedTime -= SIMULATION_STEP;
            float previousCooldown = abilityCooldown;
            abilityCooldown = Math.max(0, abilityCooldown - step);
            if (previousCooldown > 0 && abilityCooldown == 0) {
                emit(GameEvent.of(GameEvent.Type.PULSE_READY));
            }
            wave.update(step, spawnY);
            lastSimulatedDelta += step;
            if (battle.isGameOver()) {
                finishRun(false);
            } else {
                if (wave.isComplete()) {
                    completeWave();
                }
                if (state != State.VICTORY) {
                    showPendingChoices();
                }
            }
        }
        if (state != State.PLAYING) {
            accumulatedTime = 0;
        }
    }
}
