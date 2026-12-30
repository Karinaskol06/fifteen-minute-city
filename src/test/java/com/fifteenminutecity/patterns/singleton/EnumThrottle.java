package com.fifteenminutecity.patterns.singleton;

/** Singleton as an enum: Java itself promises exactly one object per constant. */
enum EnumThrottle {
    INSTANCE;

    EnumThrottle() {
        SlowSetup.run();
    }
}
