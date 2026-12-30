package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
class RealAppTime implements AppTime {

    private final long start = System.nanoTime();

    @Override
    public Duration sinceStart() {
        return Duration.ofNanos(System.nanoTime() - start);
    }

    @Override
    public void sleep(Duration time) throws InterruptedException {
        Thread.sleep(time);
    }
}
