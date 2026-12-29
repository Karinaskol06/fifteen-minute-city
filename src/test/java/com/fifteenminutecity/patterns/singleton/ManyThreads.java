package com.fifteenminutecity.patterns.singleton;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

/** Lets many threads ask for the singleton at the same moment. */
final class ManyThreads {

    private ManyThreads() {}

    /** The different objects they got. A real singleton gives a set with one. */
    static <T> Set<T> askAtOnce(int threads, Supplier<T> getInstance) throws Exception {
        // A start line: nobody goes until everybody is there
        var startLine = new CyclicBarrier(threads);
        try (var pool = Executors.newFixedThreadPool(threads)) {
            List<Future<T>> answers = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                answers.add(pool.submit(() -> {
                    startLine.await();
                    return getInstance.get();
                }));
            }
            Set<T> differentObjects = new HashSet<>();
            for (Future<T> answer : answers) {
                differentObjects.add(answer.get());
            }
            return differentObjects;
        }
    }
}
