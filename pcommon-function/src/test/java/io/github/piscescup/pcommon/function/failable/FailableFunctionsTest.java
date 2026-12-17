package io.github.piscescup.pcommon.function.failable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.function.failable.FailableFunctions.*;
import static org.junit.jupiter.api.Assertions.*;

class FailableFunctionsTest {
    @Test
    void targetNamesDisambiguateOverloadedMethodsAndDiscardedResults(@TempDir Path directory) {
        var path = directory.resolve("text.txt");
        Function<Path, String> read = uncheckedFunction(Files::readString);
        Function<Path, String> lambda = uncheckedFunction(file -> Files.readString(file));
        Runnable write = uncheckedRunnable(() -> Files.writeString(path, "hello"));
        Supplier<String> get = uncheckedSupplier(() -> Files.readString(path));
        Predicate<Path> nonEmpty = uncheckedPredicate(file -> Files.size(file) > 0);
        Consumer<Path> delete = uncheckedConsumer(Files::deleteIfExists);

        write.run();
        assertEquals("hello", read.apply(path));
        assertEquals("hello", lambda.apply(path));
        assertEquals("hello", get.get());
        assertTrue(nonEmpty.test(path));
        delete.accept(path);
        assertFalse(Files.exists(path));
    }

    @Test
    void wrapsOnlyCheckedFailuresAndPreservesTheirCauses() {
        var checked = new IOException("read failed");
        var runtime = new IllegalStateException();
        var error = new AssertionError();
        assertSame(checked, assertThrows(RuntimeException.class,
            () -> uncheckedFunction(x -> {
                throw checked;
            }).apply(1)).getCause());
        assertSame(checked, assertThrows(RuntimeException.class,
            () -> uncheckedConsumer(x -> {
                throw checked;
            }).accept(1)).getCause());
        assertSame(checked, assertThrows(RuntimeException.class,
            () -> uncheckedSupplier(() -> {
                throw checked;
            }).get()).getCause());
        assertSame(checked, assertThrows(RuntimeException.class,
            () -> uncheckedRunnable(() -> {
                throw checked;
            }).run()).getCause());
        assertSame(checked, assertThrows(RuntimeException.class,
            () -> uncheckedPredicate(x -> {
                throw checked;
            }).test(1)).getCause());
        assertSame(runtime, assertThrows(IllegalStateException.class,
            () -> uncheckedPredicate(x -> {
                throw runtime;
            }).test(1)));
        assertSame(runtime, assertThrows(IllegalStateException.class,
            () -> uncheckedFunction(x -> {
                throw runtime;
            }).apply(1)));
        assertSame(runtime, assertThrows(IllegalStateException.class,
            () -> uncheckedConsumer(x -> {
                throw runtime;
            }).accept(1)));
        assertSame(error, assertThrows(AssertionError.class,
            () -> uncheckedSupplier(() -> {
                throw error;
            }).get()));
        assertSame(error, assertThrows(AssertionError.class,
            () -> uncheckedRunnable(() -> {
                throw error;
            }).run()));
    }

    @Test
    void callablePreservesTheResultAndTheCheckedFailureWhenUsedByTheJdk() throws Exception {
        FailableCallable<String, IOException> success = () -> "read";
        Callable<String> callable = success;
        assertEquals("read", callable.call());
        var failure = new IOException("read failed");
        FailableCallable<String, IOException> broken = () -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IOException.class, broken::call));
    }

    @Test
    void rejectsMissingCallbacksWhenAdapting() {
        assertThrows(NullPointerException.class, () -> uncheckedFunction(null));
        assertThrows(NullPointerException.class, () -> uncheckedConsumer(null));
        assertThrows(NullPointerException.class, () -> uncheckedSupplier(null));
        assertThrows(NullPointerException.class, () -> uncheckedRunnable(null));
        assertThrows(NullPointerException.class, () -> uncheckedPredicate(null));
    }
}
