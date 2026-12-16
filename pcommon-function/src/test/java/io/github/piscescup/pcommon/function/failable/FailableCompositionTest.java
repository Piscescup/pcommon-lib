package io.github.piscescup.pcommon.function.failable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FailableCompositionTest {
    @Test
    void chainsCheckedAndOrdinaryMethodReferencesWithoutCasts(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("value.txt"), " 42\n");
        FailableFunction<String, Path, IOException> resolve = dir::resolve;
        var readNumber = resolve.andThenTry(Files::readString)
                .andThen(String::trim)
                .andThen(s -> Integer.parseInt(s));

        assertEquals(42, readNumber.applyOrThrow(file.getFileName().toString()));
    }

    @Test
    void propagatesTheOriginalExceptionAndSkipsRemainingSteps() {
        IOException failure = new IOException();
        FailableFunction<String, String, IOException> first = String::trim;
        FailableFunction<String, String, IOException> second = s -> { throw failure; };
        var composed = first.andThenTry(second).andThen(s -> fail("Unexpected third step"));

        assertSame(failure, assertThrows(IOException.class, () -> composed.applyOrThrow("x")));
        assertThrows(NullPointerException.class, () -> first.andThen(null));
        assertThrows(NullPointerException.class, () -> first.andThenTry(null));
    }

    @Test
    void composesFunctionsOfEveryHigherArity() throws IOException {
        FailableBinFunction<String, String, String, IOException> two = String::concat;
        FailableTriFunction<String, String, String, String, IOException> three = (a, b, c) -> a + b + c;
        FailableQuadFunction<String, String, String, String, String, IOException> four =
                (a, b, c, d) -> a + b + c + d;
        FailableQuinFunction<String, String, String, String, String, String, IOException> five =
                (a, b, c, d, e) -> a + b + c + d + e;
        FailableFunction<String, Integer, IOException> length = String::length;

        assertEquals(2, two.andThen(String::trim).andThenTry(length).applyOrThrow(" a", "b "));
        assertEquals(3, three.andThen(String::trim).andThenTry(length).applyOrThrow(" a", "b", "c "));
        assertEquals(4, four.andThen(String::trim).andThenTry(length).applyOrThrow(" a", "b", "c", "d "));
        assertEquals(5, five.andThen(String::trim).andThenTry(length).applyOrThrow(" a", "b", "c", "d", "e "));
    }

    @Test
    void composesConsumersInOrderUntilOneFails() {
        var calls = new ArrayList<String>();
        IOException failure = new IOException();
        FailableBinConsumer<String, String, IOException> first = (a, b) -> calls.add("first:" + a + b);
        var composed = first.andThen((a, b) -> calls.add("next:" + a + b))
                .andThenTry((a, b) -> { throw failure; })
                .andThen((a, b) -> fail("Unexpected fourth step"));

        assertSame(failure, assertThrows(IOException.class, () -> composed.acceptOrThrow("a", "b")));
        assertEquals(List.of("first:ab", "next:ab"), calls);
        assertThrows(NullPointerException.class, () -> first.andThen(null));
        assertThrows(NullPointerException.class, () -> first.andThenTry(null));
    }

    @Test
    void acceptsUntypedLambdasForHigherArityConsumers() throws IOException {
        var calls = new ArrayList<String>();
        FailableTriConsumer<String, String, String, IOException> three = FailableTriConsumer.empty();
        FailableQuadConsumer<String, String, String, String, IOException> four = FailableQuadConsumer.empty();
        FailableQuinConsumer<String, String, String, String, String, IOException> five = FailableQuinConsumer.empty();

        three.andThen((a, b, c) -> calls.add("ordinary:" + a + b + c))
                .andThenTry((a, b, c) -> calls.add("checked:" + a + b + c))
                .acceptOrThrow("a", "b", "c");
        four.andThen((a, b, c, d) -> calls.add("ordinary:" + a + b + c + d))
                .andThenTry((a, b, c, d) -> calls.add("checked:" + a + b + c + d))
                .acceptOrThrow("a", "b", "c", "d");
        five.andThen((a, b, c, d, e) -> calls.add("ordinary:" + a + b + c + d + e))
                .andThenTry((a, b, c, d, e) -> calls.add("checked:" + a + b + c + d + e))
                .acceptOrThrow("a", "b", "c", "d", "e");

        assertEquals(List.of("ordinary:abc", "checked:abc", "ordinary:abcd", "checked:abcd",
                "ordinary:abcde", "checked:abcde"), calls);
    }
}
