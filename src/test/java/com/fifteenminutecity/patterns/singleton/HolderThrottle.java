package com.fifteenminutecity.patterns.singleton;

/** Singleton with a holder class: safe with many threads, and created only when first needed. */
final class HolderThrottle {

    private HolderThrottle() {
        SlowSetup.run();
    }

    static HolderThrottle getInstance() {
        return Holder.INSTANCE;
    }

    /** Java loads this class on the first getInstance(), once, and makes the other threads wait. */
    private static final class Holder {
        private static final HolderThrottle INSTANCE = new HolderThrottle();
    }
}
