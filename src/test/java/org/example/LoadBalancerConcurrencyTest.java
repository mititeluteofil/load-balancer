package org.example;

import org.junit.jupiter.api.RepeatedTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadBalancerConcurrencyTest {

    private static final int THREADS = 16;

    @RepeatedTest(5)
    void concurrentDuplicateRegistrationAdmitsExactlyOne() throws InterruptedException {
        LoadBalancer loadBalancer = new LoadBalancer();
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();

        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            for (int t = 0; t < THREADS; t++) {
                executor.submit(() -> {
                    startGate.await();
                    try {
                        loadBalancer.register("instance-1");
                        successes.incrementAndGet();
                    } catch (IllegalArgumentException expected) {
                        // duplicate rejected
                    }
                    return null;
                });
            }
            startGate.countDown();
            executor.shutdown();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }

        assertEquals(1, successes.get());
        assertEquals(1, loadBalancer.getInstances().size());
    }
}
