package org.example;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoundRobinStrategyTest {

    @Test
    void cyclesThroughInstancesInOrder() {
        RoundRobinStrategy strategy = new RoundRobinStrategy();
        List<String> instances = List.of("a", "b", "c");

        assertEquals("a", strategy.select(instances));
        assertEquals("b", strategy.select(instances));
        assertEquals("c", strategy.select(instances));
        assertEquals("a", strategy.select(instances));
        assertEquals("b", strategy.select(instances));
        assertEquals("c", strategy.select(instances));
    }
}
