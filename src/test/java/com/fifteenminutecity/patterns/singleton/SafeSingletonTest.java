package com.fifteenminutecity.patterns.singleton;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The same 10 threads as in the demo, but now they all get the same object. */
class SafeSingletonTest {

    @Test
    void holderGivesEveryThreadTheSameObject() throws Exception {
        assertThat(ManyThreads.askAtOnce(10, HolderThrottle::getInstance)).hasSize(1);
    }

    @Test
    void enumGivesEveryThreadTheSameObject() throws Exception {
        assertThat(ManyThreads.askAtOnce(10, () -> EnumThrottle.INSTANCE)).hasSize(1);
    }
}
