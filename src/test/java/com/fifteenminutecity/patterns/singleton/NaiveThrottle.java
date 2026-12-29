package com.fifteenminutecity.patterns.singleton;

/** Singleton, WRONG on purpose: works with one thread, breaks with several. */
final class NaiveThrottle {

    private static NaiveThrottle instance;

    private NaiveThrottle() {
        SlowSetup.run();
    }

    static NaiveThrottle getInstance() {
        // Two threads can both see null here, and then both create an object
        if (instance == null) {
            instance = new NaiveThrottle();
        }
        return instance;
    }
}
