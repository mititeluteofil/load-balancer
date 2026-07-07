package org.example;

import java.util.List;

public interface BalancingStrategy {

    String select(List<String> instances);
}
