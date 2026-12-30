package com.fifteenminutecity.patterns.singleton;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Shows the mistake. Not part of the normal build: it depends on the timing of threads,
 * so nobody can promise that it always passes.
 */
@Tag("demo")
class NaiveThrottleDemoTest {

    @Test
    void severalThreadsCreateSeveralSingletons() throws Exception {
        var throttles = ManyThreads.askAtOnce(10, NaiveThrottle::getInstance);

        System.out.println("10 threads got " + throttles.size() + " different throttles");
        // Each one allows 1 request per second, so together they allow several
        assertThat(throttles).hasSizeGreaterThan(1);

        // One thread sees nothing wrong, so a simple test would pass
        assertThat(NaiveThrottle.getInstance()).isSameAs(NaiveThrottle.getInstance());
    }
}
