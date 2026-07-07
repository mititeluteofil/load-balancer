package org.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class LoadBalancer {

    private final List<String> instances = new CopyOnWriteArrayList<>();

    public void register(String address) {
        if (instances.contains(address)) {
            throw new IllegalArgumentException("Instance already registered: " + address);
        }
        instances.add(address);
    }

    public List<String> getInstances() {
        return List.copyOf(instances);
    }
}
