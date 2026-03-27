package org.autonomous.models;

import java.util.Arrays;

public class AnomalyModel {

    public boolean detect(double[] input) {
        // ADD THIS GUARD:
        if (input == null || input.length == 0) return false;

        double mean = Arrays.stream(input).average().orElse(0);
        double var = 0;
        for (double v : input) var += Math.pow(v - mean, 2);

        // Division safety
        return (var / input.length) > 500;
    }
}
