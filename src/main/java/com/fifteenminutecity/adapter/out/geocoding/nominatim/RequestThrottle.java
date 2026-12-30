package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import com.fifteenminutecity.config.NominatimProperties;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Singleton: Nominatim allows 1 request per second for the whole app, so there must be exactly
 * one throttle. Spring creates it.
 * It's necessary because Nominatim can block the access if simultaneous requests come often.
 */
@Component
class RequestThrottle {

    private final Duration interval;
    private final AppTime time;

    private Duration nextTurn = Duration.ZERO;

    RequestThrottle(NominatimProperties properties, AppTime time) {
        this.interval = properties.minInterval();
        this.time = time;
    }

    /** Returns when the caller may send its request. */
    // synchronized: one thread at a time. The others queue here, even while this one sleeps
    synchronized void waitForTurn() {
        Duration wait = nextTurn.minus(time.sinceStart());
        if (wait.isPositive()) {
            sleep(wait);
        }
        nextTurn = time.sinceStart().plus(interval);
    }

    private void sleep(Duration wait) {
        try {
            time.sleep(wait);
        } catch (InterruptedException e) {
            // The app is shutting down. Stop here, so the request is not sent too early
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a turn", e);
        }
    }
}
