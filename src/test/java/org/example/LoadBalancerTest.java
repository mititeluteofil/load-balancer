package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadBalancerTest {

    @Test
    void registeredInstanceIsRetrievable() {
        LoadBalancer loadBalancer = new LoadBalancer();

        loadBalancer.register("instance-1");

        assertTrue(loadBalancer.getInstances().contains("instance-1"));
    }

    @Test
    void duplicateRegistrationIsRejected() {
        LoadBalancer loadBalancer = new LoadBalancer();
        loadBalancer.register("instance-1");

        assertThrows(IllegalArgumentException.class, () -> loadBalancer.register("instance-1"));
    }

    @Test
    void registrationBeyondCapacityIsRejected() {
        LoadBalancer loadBalancer = new LoadBalancer();
        for (int i = 0; i < 10; i++) {
            loadBalancer.register("instance-" + i);
        }

        assertThrows(IllegalStateException.class, () -> loadBalancer.register("instance-10"));
    }
}
