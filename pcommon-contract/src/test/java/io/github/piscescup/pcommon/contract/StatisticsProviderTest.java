package io.github.piscescup.pcommon.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LongSummaryStatistics;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsProviderTest {
    @Test
    void acceptsJdkStatisticsWithoutExtraInterfaces() {
        StatisticsProvider<LongSummaryStatistics, RuntimeException> provider =
            () -> LongStream.of(3, 5).summaryStatistics();
        assertEquals(4, provider.statistics().getAverage());
    }

    @Test
    void propagatesCheckedFailures() {
        var failure = new IOException("scan");
        StatisticsProvider<Integer, IOException> provider = () -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IOException.class, provider::statistics));
    }
}
