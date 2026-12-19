package io.github.piscescup.pcommon.util;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LazyTest {
    @Test
    void evaluatesOnDemandAndCachesNull() {
        var calls = new AtomicInteger();
        var source = Lazy.of(calls::incrementAndGet);
        var second = source.map(i -> i + 1);
        Lazy<Integer> third = second.flatMap(i -> Lazy.of(() -> i == 2 ? null : i));
        assertFalse(source.isInitialized());
        assertFalse(third.isInitialized());
        assertEquals(Optional.empty(), third.toOptional());
        assertTrue(third.isInitialized());
        assertNull(third.get());
        assertEquals(Optional.of(2), second.toOptional());
        assertEquals(1, calls.get());
    }

    @Test
    void retriesFailedComputationsAndRejectsRecursion() {
        var calls = new AtomicInteger();
        Lazy<Integer> lazy = Lazy.of(() -> {
            if (calls.incrementAndGet() == 1) throw new IllegalArgumentException();
            return 5;
        });
        assertThrows(IllegalArgumentException.class, lazy::get);
        assertFalse(lazy.isInitialized());
        assertEquals(5, lazy.get());
        var ref = new AtomicReference<Lazy<Integer>>();
        ref.set(Lazy.of(() -> ref.get().get()));
        assertThrows(IllegalStateException.class, ref.get()::get);
        assertFalse(ref.get().isInitialized());
        assertThrows(NullPointerException.class, () -> Lazy.of(null));
        assertThrows(NullPointerException.class, () -> lazy.map(null));
        assertThrows(NullPointerException.class, () -> lazy.flatMap(null));
        assertThrows(NullPointerException.class, () -> lazy.flatMap(_ -> null).get());
    }

    @Test
    void concurrentReadersShareOnePublication() throws Exception {
        var calls = new AtomicInteger();
        var proceed = new CountDownLatch(1);
        var entered = new CountDownLatch(1);
        var value = Lazy.of(() -> {
            calls.incrementAndGet();
            entered.countDown();
            try {
                assertTrue(proceed.await(10, TimeUnit.SECONDS));
            } catch (InterruptedException failure) {
                throw new AssertionError(failure);
            }
            return new Object();
        });
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new ArrayList<Future<Object>>();
            for (int i = 0; i < 32; i++) futures.add(pool.submit(value::get));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            assertFalse(value.isInitialized());
            proceed.countDown();
            for (var future : futures) assertSame(value.get(), future.get(10, TimeUnit.SECONDS));
            assertEquals(1, calls.get());
        }
    }
}
