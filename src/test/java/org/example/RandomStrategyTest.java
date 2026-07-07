package org.example;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomStrategyTest {

    @Test
    void selectsInstanceGivenBySuppliedRandom() {
        Random alwaysOne = new Random() {
            @Override
            public int nextInt(int bound) {
                return 1;
            }
        };
        RandomStrategy strategy = new RandomStrategy(alwaysOne);

        assertEquals("b", strategy.select(List.of("a", "b", "c")));
    }

    @Test
    void selectsOnlyRegisteredInstances() {
        RandomStrategy strategy = new RandomStrategy();
        List<String> instances = List.of("a", "b", "c");

        for (int i = 0; i < 100; i++) {
            assertTrue(instances.contains(strategy.select(instances)));
        }
    }
}
