package org.example;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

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

    @Test
    void roundRobinDistributesEvenlyUnderContention() throws InterruptedException {
        int callsPerThread = 1_000;
        int instanceCount = 4;
        LoadBalancer loadBalancer = new LoadBalancer(new RoundRobinStrategy());
        for (int i = 0; i < instanceCount; i++) {
            loadBalancer.register("instance-" + i);
        }
        ConcurrentHashMap<String, LongAdder> counts = new ConcurrentHashMap<>();
        CountDownLatch startGate = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            for (int t = 0; t < 8; t++) {
                executor.submit(() -> {
                    startGate.await();
                    for (int i = 0; i < callsPerThread; i++) {
                        counts.computeIfAbsent(loadBalancer.get(), k -> new LongAdder()).increment();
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

        long expectedPerInstance = 8L * callsPerThread / instanceCount;
        assertEquals(instanceCount, counts.size());
        counts.forEach((instance, count) -> assertEquals(expectedPerInstance, count.sum(), instance));
    }
}
