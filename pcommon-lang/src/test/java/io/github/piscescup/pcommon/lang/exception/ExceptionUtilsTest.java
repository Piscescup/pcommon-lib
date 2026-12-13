package io.github.piscescup.pcommon.lang.exception;

import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionUtilsTest {
    @Test
    void searchesFromTheOutsideAndKeepsTheOriginalInstances() {
        var root = new FileNotFoundException("file");
        var wrapped = new IOException(root);
        var error = new IllegalStateException(wrapped);
        error.addSuppressed(new IllegalArgumentException());
        assertSame(root, ExceptionUtils.getRootCause(error));
        assertSame(root, ExceptionUtils.getRootCause(root));
        assertSame(wrapped, ExceptionUtils.findCause(error, IOException.class).orElseThrow());
        assertSame(error, ExceptionUtils.findCause(error, RuntimeException.class).orElseThrow());
        assertTrue(ExceptionUtils.findCause(error, IllegalArgumentException.class).isEmpty());
        assertThrows(NullPointerException.class, () -> ExceptionUtils.getRootCause(null));
    }

    @Test
    void terminatesCyclesAndReturnsAnImmutableSnapshot() {
        var first = new Exception();
        var second = new Exception(first);
        first.initCause(second);
        var chain = ExceptionUtils.getCauseChain(first);
        assertEquals(List.of(first, second), chain);
        assertSame(second, ExceptionUtils.getRootCause(first));
        assertTrue(ExceptionUtils.findCause(first, IOException.class).isEmpty());
        assertThrows(UnsupportedOperationException.class, chain::clear);
    }
}
