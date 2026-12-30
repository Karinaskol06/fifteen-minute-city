package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;

/** Time that stands still. Only sleep() moves it, and it does so at once. */
class FakeAppTime implements AppTime {

    private Duration now = Duration.ZERO;
    private final List<Duration> sleeps = new ArrayList<>();

    @Override
    public Duration sinceStart() {
        Duration seen = current();
        // A tiny real pause: without a lock in the throttle, other threads see the same time
        LockSupport.parkNanos(100_000);
        return seen;
    }

    private synchronized Duration current() {
        return now;
    }

    @Override
    public synchronized void sleep(Duration time) {
        sleeps.add(time);
        now = now.plus(time);
    }

    /** Something else took this long. */
    synchronized void pass(Duration time) {
        now = now.plus(time);
    }

    synchronized List<Duration> sleeps() {
        return List.copyOf(sleeps);
    }
}
