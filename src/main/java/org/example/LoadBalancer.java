package org.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class LoadBalancer {

    private static final int MAX_INSTANCES = 10;

    private final List<String> instances = new CopyOnWriteArrayList<>();

    public void register(String address) {
        if (instances.contains(address)) {
            throw new IllegalArgumentException("Instance already registered: " + address);
        }
        if (instances.size() >= MAX_INSTANCES) {
            throw new IllegalStateException("Capacity of " + MAX_INSTANCES + " instances reached");
        }
        instances.add(address);
    }

    public List<String> getInstances() {
        return List.copyOf(instances);
    }
}
