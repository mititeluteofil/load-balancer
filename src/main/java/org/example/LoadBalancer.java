package org.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class LoadBalancer {

    private static final int MAX_INSTANCES = 10;

    private final List<String> instances = new CopyOnWriteArrayList<>();
    private final BalancingStrategy strategy;

    public LoadBalancer() {
        this(new RandomStrategy());
    }

    public LoadBalancer(BalancingStrategy strategy) {
        this.strategy = strategy;
    }

    public String get() {
        if (instances.isEmpty()) {
            throw new IllegalStateException("No instances registered");
        }
        return strategy.select(instances);
    }

    public synchronized void register(String address) {
        if (instances.contains(address)) {
            throw new IllegalArgumentException("Instance already registered: " + address);
        }
        if (instances.size() >= MAX_INSTANCES) {
            throw new IllegalStateException("Capacity of " + MAX_INSTANCES + " instances reached");
        }
        instances.add(address);
    }

    public synchronized void deregister(String address) {
        if (!instances.remove(address)) {
            throw new IllegalArgumentException("Instance not registered: " + address);
        }
    }

    public List<String> getInstances() {
        return List.copyOf(instances);
    }
}
