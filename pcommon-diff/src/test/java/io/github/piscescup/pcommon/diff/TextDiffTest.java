package io.github.piscescup.pcommon.diff;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TextDiffTest {
    @Test
    void formatsReplacementsAndDistinguishesUnterminatedLines() {
        var diff = TextDiff.lines("one\r\ntwo\nthree", "one\r\nTWO\nthree");
        assertEquals("--- a\n+++ b\n@@ -1,3 +1,3 @@\n one\r\n-two\n+TWO\n three\n\\ No newline at end of file\n",
            UnifiedDiffFormatter.format(diff, "a", "b", 1));
        assertEquals("--- a\n+++ b\n@@ -2 +2 @@\n-two\n+TWO\n",
            UnifiedDiffFormatter.format(diff, "a", "b", 0));
        assertEquals("--- before\n+++ after\n@@ -1 +1 @@\n-x\n\\ No newline at end of file\n+x\n",
            UnifiedDiffFormatter.format(TextDiff.lines("x", "x\n")));
        assertEquals(2, TextDiff.lines("a\r\n", "a\n").distance());
        assertEquals("", UnifiedDiffFormatter.format(TextDiff.lines("\n", "\n")));
        assertEquals("", UnifiedDiffFormatter.format(TextDiff.lines("", "")));
    }

    @Test
    void handlesEmptyRangesAndSeparateHunks() {
        var diff = TextDiff.lines("", "a\n\n", 2, Duration.ofSeconds(1));
        assertEquals("--- before\n+++ after\n@@ -0,0 +1,2 @@\n+a\n+\n", UnifiedDiffFormatter.format(diff));
        assertEquals("--- before\n+++ after\n@@ -1,2 +0,0 @@\n-a\n-\n", UnifiedDiffFormatter.format(diff.reverse()));
        var changes = TextDiff.lines("a\nb\nc\n", "x\na\nb\nc\ny\n");
        assertEquals("--- old\n+++ new\n@@ -0,0 +1 @@\n+x\n@@ -3,0 +5 @@\n+y\n",
            UnifiedDiffFormatter.format(changes, "old", "new", 0));
        assertThrows(IllegalArgumentException.class, () -> UnifiedDiffFormatter.format(diff, "a\r", "b", 1));
        assertThrows(IllegalArgumentException.class, () -> UnifiedDiffFormatter.format(diff, "a", "b\n", 1));
    }
}
