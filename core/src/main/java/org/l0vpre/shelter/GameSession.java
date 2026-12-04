package org.l0vpre.shelter;

public class GameSession {
    public enum State { MENU, PLAYING, PAUSED, EXPANDING, PREPARING, GAME_OVER, WAVE_COMPLETE }

    private State state = State.MENU;
    private Barricade barricade;
    private Battle battle;
    private WaveController wave;
    private Inventory inventory;
    private SupplyController supply;
    private ExpansionController expansion;
    private float abilityCooldown;
    private int refreshesRemaining;
    private int currentWave;
    private int completedWaves;

    public State getState() {
        return state;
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
        supply = new SupplyController();
        supply.addFinds(inventory);
        state = State.PREPARING;
        return true;
    }

    public SupplyController getSupply() {
        return supply;
    }

    public void start() {
        inventory = new Inventory();
        barricade = new Barricade(100);
        battle = new Battle(barricade, 270, 210, 304);
        supply = null;
        expansion = new ExpansionController(inventory.getBackpack(), 12);
        wave = null;
        abilityCooldown = 0;
        refreshesRemaining = 3;
        currentWave = 0;
        completedWaves = 0;
        state = State.EXPANDING;
    }

    public int getRefreshesRemaining() {
        return refreshesRemaining;
    }

    public boolean refreshFinds() {
        if (state != State.PREPARING || refreshesRemaining == 0) {
            return false;
        }
        inventory.discardFinds();
        supply.addFinds(inventory);
        refreshesRemaining--;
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
        wave = new WaveController(battle);
        currentWave++;
        state = State.PLAYING;
        return true;
    }

    public void openSupply() {
        if (state == State.WAVE_COMPLETE) {
            supply = new SupplyController();
            supply.addFinds(inventory);
            state = State.PREPARING;
        }
    }

    public float getAbilityCooldown() {
        return abilityCooldown;
    }

    public boolean useAbility() {
        if (state != State.PLAYING || abilityCooldown > 0) {
            return false;
        }

        battle.pulse();
        abilityCooldown = 15;
        wave.checkComplete();
        if (wave.isComplete()) {
            completeWave();
        }
        return true;
    }

    private void completeWave() {
        completedWaves++;
        state = State.WAVE_COMPLETE;
    }

    public void pause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
        }
    }

    public boolean resume() {
        if (state != State.PAUSED) {
            return false;
        }
        state = State.PLAYING;
        return true;
    }

    public void menu() {
        state = State.MENU;
    }

    public void update(float delta, float spawnY) {
        if (state != State.PLAYING) {
            return;
        }

        abilityCooldown = Math.max(0, abilityCooldown - Math.max(0, delta));
        wave.update(delta, spawnY);
        if (battle.isGameOver()) {
            state = State.GAME_OVER;
        } else if (wave.isComplete()) {
            completeWave();
        }
    }
}
