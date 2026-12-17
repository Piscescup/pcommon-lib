package io.github.piscescup.pcommon.util.result;

import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.function.failable.FailableSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TryTest {
    @Test
    void chainsCheckedAndUncheckedOperations(@TempDir Path directory) throws Exception {
        Path path = Files.writeString(directory.resolve("port"), " 8080\n");
        FailableSupplier<String, IOException> read = () -> Files.readString(path);
        Try<Integer> port = Try.of(read).map(String::trim).map(Integer::parseInt);
        assertTrue(port.isSuccess());
        assertFalse(port.isFailure());
        assertEquals(8080, port.getOrThrow());
        assertEquals(Optional.of(8080), port.toOptional());

        FailableFunction<CharSequence, Integer, IOException> length = value -> value.length();
        Try<Number> number = Try.of(read).map(length);
        assertEquals(6, number.getOrThrow());
    }

    @Test
    void runsOnceEvenWhenTheResultIsReadRepeatedly() {
        var calls = new AtomicInteger();
        var result = Try.of(calls::incrementAndGet);
        assertEquals(1, calls.get());
        assertEquals(1, result.getOrElse(0));
        assertEquals(1, result.getOrElse(0));
        assertEquals(1, calls.get());
    }

    @Test
    void keepsTheOriginalExceptionAndSkipsFurtherTransformations() {
        var cause = new IOException("missing");
        Try<String> result = Try.of(() -> {
            throw cause;
        });
        assertTrue(result.isFailure());
        assertFalse(result.isSuccess());
        var skipped = result.map(value -> fail("map on failure"))
            .flatMap(value -> fail("flatMap on failure"));
        assertSame(cause, assertThrows(IOException.class, skipped::getOrThrow));
        assertEquals("default", result.getOrElse("default"));
        assertTrue(result.toOptional().isEmpty());
    }

    @Test
    void capturesExceptionsFromMappersAndRecovery() {
        var invalid = Try.success("abc").map(Integer::parseInt);
        assertThrows(NumberFormatException.class, invalid::getOrThrow);
        var cause = new IOException();
        var mapped = Try.success(1).map(value -> {
            throw cause;
        });
        var chained = Try.success(1).flatMap(value -> {
            throw cause;
        });
        var recovered = invalid.recover(error -> {
            throw cause;
        });
        for (Try<?> result : List.of(mapped, chained, recovered)) {
            assertSame(cause, assertThrows(IOException.class, result::getOrThrow));
        }
    }

    @Test
    void flatMapAndRecoverWithReturnTheNestedResult() throws Exception {
        var alternative = Try.success(42);
        var chained = Try.success("42").flatMap(text -> Try.of(() -> Integer.parseInt(text)));
        assertEquals(alternative, chained);
        var cause = new IOException("retry");
        Try<Integer> failure = Try.failure(cause);
        assertSame(failure, chained.flatMap(ignored -> failure));
        assertSame(alternative, failure.recoverWith(error -> alternative));
        assertEquals(5, failure.recover(error -> error.getMessage().length()).getOrThrow());
        assertSame(chained, chained.recover(error -> fail("recover on success")));
        assertSame(chained, chained.recoverWith(error -> fail("recoverWith on success")));
    }

    @Test
    void observersSeeOnlyTheMatchingBranchAndDoNotReplaceTheResult() {
        var seen = new ArrayList<Object>();
        var success = Try.success(42);
        var cause = new IOException();
        var failure = Try.failure(cause);
        assertSame(success, success.onSuccess(seen::add).onFailure(seen::add));
        assertSame(failure, failure.onSuccess(seen::add).onFailure(seen::add));
        assertEquals(List.of(42, cause), seen);
        var observerError = new IllegalStateException();
        assertSame(observerError, assertThrows(IllegalStateException.class, () ->
            success.onSuccess(value -> {
                throw observerError;
            })));
    }

    @Test
    void acceptsNullSuccessAndVoidActions() throws Exception {
        var calls = new AtomicInteger();
        Try<Void> result = Try.run(calls::incrementAndGet);
        assertEquals(1, calls.get());
        assertTrue(result.isSuccess());
        assertNull(result.getOrThrow());
        assertTrue(result.toOptional().isEmpty());
        assertNull(Try.<String>success(null).getOrElse("fallback"));
        assertEquals("null", result.map(String::valueOf).getOrThrow());
        assertThrows(IOException.class, Try.run(() -> {
            throw new IOException();
        })::getOrThrow);
    }

    @Test
    void rejectsNullInputsAndCapturesANullResultFromFlatMap() {
        assertThrows(NullPointerException.class, () -> Try.of(null));
        assertThrows(NullPointerException.class, () -> Try.run(null));
        assertThrows(NullPointerException.class, () -> Try.failure(null));
        assertThrows(NullPointerException.class, () -> new Try.Failure<>(null));
        assertThrows(NullPointerException.class, () -> Try.failure(new IOException()).map(null));
        assertThrows(NullPointerException.class, () -> Try.success(42).recover(null));
        var invalid = Try.success(42).flatMap(value -> null);
        assertTrue(invalid.isFailure());
        assertThrows(NullPointerException.class, invalid::getOrThrow);
    }

    @Test
    void propagatesErrors() {
        var error = new AssertionError();
        assertSame(error, assertThrows(AssertionError.class, () -> Try.of(() -> {
            throw error;
        })));
        assertSame(error, assertThrows(AssertionError.class, () ->
            Try.success(1).map(value -> {
                throw error;
            })));
    }

    @Test
    void restoresInterruptStatusWhenCatchingInterruptedException() {
        var cause = new InterruptedException();
        try {
            var result = Try.run(() -> {
                throw cause;
            });
            assertTrue(Thread.currentThread().isInterrupted());
            assertSame(cause, assertThrows(InterruptedException.class, result::getOrThrow));
        } finally {
            Thread.interrupted();
        }
    }
}
