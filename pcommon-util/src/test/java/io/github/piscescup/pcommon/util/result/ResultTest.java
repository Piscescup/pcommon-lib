package io.github.piscescup.pcommon.util.result;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ResultTest {
    private final Result<Integer, String> ok = Result.ok(8080);
    private final Result<Integer, String> error = Result.err("invalid");

    @Test
    void mapsOnlyTheActiveBranch() {
        assertTrue(ok.isOk());
        assertFalse(ok.isErr());
        assertTrue(error.isErr());
        assertFalse(error.isOk());
        assertEquals(Result.ok(8081), ok.map(i -> i + 1));
        assertEquals(Result.err("bad"), ok.flatMap(_ -> Result.err("bad")));
        assertEquals(ok, ok.mapError(_ -> fail()));
        assertEquals(error, error.map(_ -> fail()));
        assertEquals(error, error.flatMap(_ -> fail()));
        assertEquals(Result.err(7), error.mapError(String::length));
        assertEquals("8080", ok.fold(Object::toString, _ -> fail()));
        assertEquals("invalid", error.fold(_ -> fail(), s -> s));
        assertEquals(80, error.getOrElse(80));
        assertEquals(Optional.of(8080), ok.toOptional());
        assertEquals(Optional.empty(), error.toOptional());
    }

    @Test
    void nullIsAValidSuccessButNeverAnError() {
        Result<Integer, String> empty = ok.map(_ -> null);
        assertTrue(empty.isOk());
        assertNull(empty.getOrElse(80));
        assertTrue(empty.toOptional().isEmpty());
        assertThrows(NullPointerException.class, () -> Result.err(null));
        assertThrows(NullPointerException.class, () -> error.mapError(_ -> null));
        assertThrows(NullPointerException.class, () -> ok.flatMap(_ -> null));
    }

    @Test
    void validatesCallbacksEagerlyAndPropagatesTheirExceptions() {
        assertThrows(NullPointerException.class, () -> error.map(null));
        assertThrows(NullPointerException.class, () -> error.flatMap(null));
        assertThrows(NullPointerException.class, () -> ok.mapError(null));
        assertThrows(NullPointerException.class, () -> ok.fold(i -> i, null));
        assertThrows(NullPointerException.class, () -> error.fold(null, e -> e));
        var failure = new IllegalArgumentException();
        assertSame(failure, assertThrows(IllegalArgumentException.class, () -> ok.map(_ -> { throw failure; })));
    }
}
