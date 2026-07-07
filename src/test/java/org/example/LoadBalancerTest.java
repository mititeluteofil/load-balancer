package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void getReturnsARegisteredInstance() {
        LoadBalancer loadBalancer = new LoadBalancer();
        loadBalancer.register("instance-1");
        loadBalancer.register("instance-2");

        assertTrue(loadBalancer.getInstances().contains(loadBalancer.get()));
    }

    @Test
    void getOnEmptyBalancerThrows() {
        LoadBalancer loadBalancer = new LoadBalancer();

        assertThrows(IllegalStateException.class, loadBalancer::get);
    }

    @Test
    void deregisteredInstanceIsNeverReturned() {
        LoadBalancer loadBalancer = new LoadBalancer(new RoundRobinStrategy());
        loadBalancer.register("instance-1");
        loadBalancer.register("instance-2");

        loadBalancer.deregister("instance-1");

        for (int i = 0; i < 10; i++) {
            assertEquals("instance-2", loadBalancer.get());
        }
    }

    @Test
    void deregisterUnknownInstanceThrows() {
        LoadBalancer loadBalancer = new LoadBalancer();

        assertThrows(IllegalArgumentException.class, () -> loadBalancer.deregister("instance-1"));
    }
}
