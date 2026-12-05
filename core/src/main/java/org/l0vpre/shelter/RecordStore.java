package org.l0vpre.shelter;

import com.badlogic.gdx.Preferences;

public class RecordStore {
    private final Preferences preferences;
    private long bestScore;
    private boolean error;
    private boolean readFailed;
    private boolean dirty;

    public RecordStore(Preferences preferences) {
        this.preferences = preferences;
        try {
            if (preferences == null) {
                throw new IllegalStateException("Preferences unavailable");
            }
            bestScore = Math.max(0, preferences.getLong("bestScore", 0));
        } catch (RuntimeException exception) {
            error = true;
            readFailed = true;
        }
    }

    public long getBestScore() {
        return bestScore;
    }

    public boolean hasError() {
        return error;
    }

    public boolean update(long score) {
        boolean newRecord = score > bestScore;
        if (newRecord) {
            bestScore = score;
            dirty = true;
        }
        if (dirty && !readFailed) {
            try {
                preferences.putLong("bestScore", bestScore);
                preferences.flush();
                dirty = false;
                error = false;
            } catch (RuntimeException exception) {
                error = true;
            }
        }
        return newRecord;
    }
}
