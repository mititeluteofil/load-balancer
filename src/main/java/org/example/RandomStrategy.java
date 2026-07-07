package org.example;

import java.util.List;
import java.util.Random;

public class RandomStrategy implements BalancingStrategy {

    private final Random random;

    public RandomStrategy() {
        this(new Random());
    }

    public RandomStrategy(Random random) {
        this.random = random;
    }

    @Override
    public String select(List<String> instances) {
        return instances.get(random.nextInt(instances.size()));
    }
}
