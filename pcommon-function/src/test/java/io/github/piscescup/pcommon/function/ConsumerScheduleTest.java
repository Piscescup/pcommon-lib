package io.github.piscescup.pcommon.function;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class ConsumerScheduleTest {
    @Test
    void schedulesReferenceConsumersInSnapshotOrder() {
        checkSchedule(BinConsumer::schedule, task -> (a, b) -> task.run(),
            (BinConsumer<Integer, Integer> action) -> action.accept(1, 2));
        checkSchedule(QuadConsumer::schedule, task -> (a, b, c, d) -> task.run(),
            (QuadConsumer<Integer, Integer, Integer, Integer> action) -> action.accept(1, 2, 3, 4));
        checkSchedule(QuinConsumer::schedule, task -> (a, b, c, d, e) -> task.run(),
            (QuinConsumer<Integer, Integer, Integer, Integer, Integer> action) -> action.accept(1, 2, 3, 4, 5));
    }

    @Test
    void schedulesMixedConsumersInSnapshotOrder() {
        checkSchedule(ObjBooleanConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjBooleanConsumer<String> action) -> action.accept("value", true));
        checkSchedule(ObjByteConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjByteConsumer<String> action) -> action.accept("value", (byte) 2));
        checkSchedule(ObjCharConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjCharConsumer<String> action) -> action.accept("value", 'x'));
        checkSchedule(ObjShortConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjShortConsumer<String> action) -> action.accept("value", (short) 2));
        checkSchedule(ObjIntConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjIntConsumer<String> action) -> action.accept("value", 2));
        checkSchedule(ObjLongConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjLongConsumer<String> action) -> action.accept("value", 2L));
        checkSchedule(ObjFloatConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjFloatConsumer<String> action) -> action.accept("value", 2.5f));
        checkSchedule(ObjDoubleConsumer::schedule, task -> (item, value) -> task.run(),
            (ObjDoubleConsumer<String> action) -> action.accept("value", 2.5));
    }

    private static <C> void checkSchedule(Function<Collection<C>, C> schedule,
                                          Function<Runnable, C> adapt, Consumer<C> invoke) {
        var history = new ArrayList<String>();
        var callbacks = new ArrayList<C>();
        var empty = schedule.apply(callbacks);
        callbacks.add(adapt.apply(() -> {
            history.add("first");
            callbacks.clear();
        }));
        callbacks.add(adapt.apply(() -> history.add("second")));
        var action = schedule.apply(callbacks);
        callbacks.add(null);

        assertThrows(NullPointerException.class, () -> schedule.apply(null));
        assertThrows(NullPointerException.class, () -> schedule.apply(callbacks));
        invoke.accept(empty);
        assertTrue(history.isEmpty());
        invoke.accept(action);
        invoke.accept(action);
        assertEquals(List.of("first", "second", "first", "second"), history);
    }
}
