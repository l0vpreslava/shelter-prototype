package org.l0vpre.shelter;

import com.badlogic.gdx.Preferences;
import java.lang.reflect.Proxy;
import org.junit.Test;
import static org.junit.Assert.*;

public class RecordStoreTest {
    private static class Fake {
        long value;
        int writes;
        int flushes;
        boolean failRead;
        boolean failWrite;
        boolean failFlush;

        Preferences preferences() {
            return (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
                    new Class<?>[] {Preferences.class}, (proxy, method, args) -> {
                        if (method.getName().equals("getLong")) {
                            if (failRead) {
                                throw new IllegalStateException("read failed");
                            }
                            return value;
                        }
                        if (method.getName().equals("putLong")) {
                            if (failWrite) {
                                throw new IllegalStateException("write failed");
                            }
                            value = (long) args[1];
                            writes++;
                            return proxy;
                        }
                        if (method.getName().equals("flush")) {
                            flushes++;
                            if (failFlush) {
                                throw new IllegalStateException("flush failed");
                            }
                            return null;
                        }
                        throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    @Test
    public void bestScorePersistsAndDoesNotDecrease() {
        Fake fake = new Fake();
        RecordStore records = new RecordStore(fake.preferences());
        assertEquals(0, records.getBestScore());
        assertTrue(records.update(150));
        assertEquals(1, fake.writes);
        assertEquals(1, fake.flushes);
        assertFalse(records.update(150));
        assertFalse(records.update(20));
        assertEquals(1, fake.writes);
        assertEquals(150, new RecordStore(fake.preferences()).getBestScore());
        assertFalse(records.hasError());
    }

    @Test
    public void errorsKeepMemoryValueAndNeverOverwriteUnknownRecord() {
        Fake fake = new Fake();
        fake.failRead = true;
        RecordStore unreadable = new RecordStore(fake.preferences());
        assertTrue(unreadable.update(200));
        assertEquals(200, unreadable.getBestScore());
        assertEquals(0, fake.writes);
        assertTrue(unreadable.hasError());

        fake.failRead = false;
        fake.failWrite = true;
        RecordStore unwritable = new RecordStore(fake.preferences());
        assertTrue(unwritable.update(100));
        assertEquals(100, unwritable.getBestScore());
        assertTrue(unwritable.hasError());
    }
    @Test
    public void failedFlushRetriesBestOnNextResult() {
        Fake fake = new Fake();
        fake.value = -10;
        RecordStore records = new RecordStore(fake.preferences());
        assertEquals(0, records.getBestScore());
        fake.failFlush = true;
        assertTrue(records.update(200));
        assertTrue(records.hasError());
        assertEquals(200, records.getBestScore());
        assertEquals(1, fake.flushes);
        fake.failFlush = false;
        assertFalse(records.update(50));
        assertEquals(200, fake.value);
        assertEquals(2, fake.flushes);
        assertFalse(records.hasError());
        assertFalse(records.update(100));
        assertEquals(2, fake.flushes);
    }

}
