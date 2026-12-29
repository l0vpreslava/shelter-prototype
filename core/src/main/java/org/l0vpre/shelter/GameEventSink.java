package org.l0vpre.shelter;

@FunctionalInterface
public interface GameEventSink {
    GameEventSink NONE = event -> {
    };

    void emit(GameEvent event);

    /**
     * Returns a sink that cannot interrupt the simulation. Consumer failures are
     * reported by the consumer itself; the model only guards against RuntimeExceptions.
     */
    static GameEventSink safe(GameEventSink sink) {
        if (sink == null || sink == NONE) {
            return NONE;
        }
        return event -> {
            try {
                sink.emit(event);
            } catch (RuntimeException ignored) {
                // The audio backend reports its own errors once; mechanics must continue.
            }
        };
    }
}
