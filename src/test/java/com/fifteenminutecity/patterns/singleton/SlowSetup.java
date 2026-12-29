package com.fifteenminutecity.patterns.singleton;

/** Pretends that creating the object takes time, like reading a file. It makes the mistake easy to see. */
final class SlowSetup {

    private SlowSetup() {}

    static void run() {
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
