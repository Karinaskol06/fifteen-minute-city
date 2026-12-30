package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.fifteenminutecity.config.NominatimProperties;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class RequestThrottleTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);
    private static final NominatimProperties PROPERTIES =
            new NominatimProperties("http://localhost", "test@example.com", ONE_SECOND);

    private final FakeAppTime time = new FakeAppTime();
    private final RequestThrottle throttle = new RequestThrottle(PROPERTIES, time);

    // ---- Pattern proof ----

    record FirstUser(RequestThrottle throttle) {}

    record SecondUser(RequestThrottle throttle) {}

    @Test
    void springGivesTheSameThrottleToEveryone() {
        try (var spring = new AnnotationConfigApplicationContext()) {
            spring.registerBean(NominatimProperties.class, () -> PROPERTIES);
            spring.register(RealAppTime.class, RequestThrottle.class, FirstUser.class, SecondUser.class);
            spring.refresh();

            assertThat(spring.getBean(FirstUser.class).throttle())
                    .isSameAs(spring.getBean(SecondUser.class).throttle());
        }
    }

    @Test
    void twentyThreadsGoOneSecondApart() throws Exception {
        var startLine = new CyclicBarrier(20);
        try (var pool = Executors.newFixedThreadPool(20)) {
            List<Future<?>> callers = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                callers.add(pool.submit(() -> {
                    startLine.await();
                    throttle.waitForTurn();
                    return null;
                }));
            }
            for (Future<?> caller : callers) {
                caller.get();
            }
        }

        // The first one goes at once, each of the other 19 waits a second more
        assertThat(time.sleeps()).isEqualTo(Collections.nCopies(19, ONE_SECOND));
    }

    /** What happens if somebody writes "new RequestThrottle()". */
    @Test
    void twoThrottlesLetTwoRequestsThroughAtOnce() {
        var secondThrottle = new RequestThrottle(PROPERTIES, time);

        throttle.waitForTurn();
        secondThrottle.waitForTurn();

        assertThat(time.sleeps()).isEmpty();
    }

    // ---- The rules of waiting ----

    @Test
    void waitsOnlyForTheRestOfTheSecond() {
        throttle.waitForTurn();
        time.pass(Duration.ofMillis(300));
        throttle.waitForTurn();

        assertThat(time.sleeps()).containsExactly(Duration.ofMillis(700));
    }

    @Test
    void doesNotWaitAfterALongBreak() {
        throttle.waitForTurn();
        time.pass(Duration.ofMinutes(5));
        throttle.waitForTurn();

        assertThat(time.sleeps()).isEmpty();
    }

    @Test
    void interruptedCallerDoesNotGetATurn() {
        var interrupted = new RequestThrottle(PROPERTIES, new AppTime() {
            @Override
            public Duration sinceStart() {
                return Duration.ZERO;
            }

            @Override
            public void sleep(Duration time) throws InterruptedException {
                throw new InterruptedException();
            }
        });
        interrupted.waitForTurn();

        assertThatIllegalStateException().isThrownBy(interrupted::waitForTurn);
        // Also clears the flag, so it doesn't disturb the next test
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void realTimeReallyPasses() throws InterruptedException {
        var realTime = new RealAppTime();

        realTime.sleep(Duration.ofMillis(50));

        assertThat(realTime.sinceStart()).isBetween(Duration.ofMillis(40), Duration.ofSeconds(5));
    }
}
