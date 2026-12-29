package org.l0vpre.shelter;

public class ExpansionController {
    public static final int POINTS = 6;
    private final int points;
    private final Backpack backpack;
    private final boolean[][] selected = new boolean[Backpack.SIZE][Backpack.SIZE];
    private int count;
    private boolean confirmed;
    private GameEventSink eventSink = GameEventSink.NONE;

    public ExpansionController(Backpack backpack) {
        this(backpack, POINTS);
    }

    public ExpansionController(Backpack backpack, int points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Expansion points must be positive");
        }
        this.backpack = backpack;
        this.points = points;
    }

    public static boolean isExpansionWave(int wave) {
        return wave == 1 || (wave >= 4 && wave <= 28 && (wave - 1) % 3 == 0);
    }

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
    }

    public int getRemaining() {
        return points - count;
    }

    public boolean isSelected(int row, int column) {
        return row >= 0 && row < Backpack.SIZE && column >= 0 && column < Backpack.SIZE
                && selected[row][column];
    }

    public boolean toggle(int row, int column) {
        if (confirmed || row < 0 || row >= Backpack.SIZE || column < 0 || column >= Backpack.SIZE
                || backpack.isOpen(row, column)) {
            return false;
        }
        if (selected[row][column]) {
            selected[row][column] = false;
            count--;
            eventSink.emit(GameEvent.of(GameEvent.Type.EXPAND_OFF));
            return true;
        }
        if (count == points) {
            return false;
        }
        selected[row][column] = true;
        count++;
        eventSink.emit(GameEvent.of(GameEvent.Type.EXPAND_ON));
        return true;
    }

    public void reset() {
        if (confirmed) {
            return;
        }
        boolean hadSelection = count > 0;
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                selected[row][column] = false;
            }
        }
        count = 0;
        if (hadSelection) {
            eventSink.emit(GameEvent.of(GameEvent.Type.EXPAND_RESET));
        }
    }

    public boolean confirm() {
        if (confirmed || count != points) {
            return false;
        }
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (selected[row][column]) {
                    backpack.openCell(row, column);
                }
            }
        }
        confirmed = true;
        eventSink.emit(GameEvent.of(GameEvent.Type.EXPAND_CONFIRM));
        return true;
    }
}
