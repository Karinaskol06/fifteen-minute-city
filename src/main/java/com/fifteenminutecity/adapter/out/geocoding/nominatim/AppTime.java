package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import java.time.Duration;

/** Time for the throttle. Tests replace it with a fake one, so they don't wait. */
interface AppTime {

    /** Grows all the time and never goes back, unlike the clock of the computer. */
    Duration sinceStart();

    void sleep(Duration time) throws InterruptedException;
}
