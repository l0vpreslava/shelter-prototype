package org.l0vpre.shelter;

public class GameSession {
    public enum State { MENU, PLAYING, PAUSED, GAME_OVER, WAVE_COMPLETE }

    private State state = State.MENU;
    private Barricade barricade;
    private Battle battle;
    private WaveController wave;

    public State getState() {
        return state;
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

    public void start() {
        barricade = new Barricade(100);
        battle = new Battle(barricade, 270, 210, 304);
        wave = new WaveController(battle);
        state = State.PLAYING;
    }

    public void pause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
        }
    }

    public void resume() {
        if (state == State.PAUSED) {
            state = State.PLAYING;
        }
    }

    public void menu() {
        state = State.MENU;
    }

    public void update(float delta, float spawnY) {
        if (state != State.PLAYING) {
            return;
        }

        wave.update(delta, spawnY);
        if (battle.isGameOver()) {
            state = State.GAME_OVER;
        } else if (wave.isComplete()) {
            state = State.WAVE_COMPLETE;
        }
    }
}
