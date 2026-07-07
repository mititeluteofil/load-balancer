package org.example;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinStrategy implements BalancingStrategy {

    private final AtomicInteger position = new AtomicInteger();

    @Override
    public String select(List<String> instances) {
        // floorMod: getAndIncrement eventually overflows negative and % would yield a negative index
        int index = Math.floorMod(position.getAndIncrement(), instances.size());
        return instances.get(index);
    }
}
