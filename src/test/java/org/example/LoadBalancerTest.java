package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadBalancerTest {

    @Test
    void registeredInstanceIsRetrievable() {
        LoadBalancer loadBalancer = new LoadBalancer();

        loadBalancer.register("instance-1");

        assertTrue(loadBalancer.getInstances().contains("instance-1"));
    }
}
