package org.autonomous.models;

import java.util.Arrays;

public class AutoencoderModel {

    public double score(double[] input) {
        if (input == null || input.length == 0) return 0.0; // Safety check

        double mean = Arrays.stream(input).average().orElse(0);
        if (mean == 0) return 0.0; // Avoid NaN if all inputs are zero

        double error = 0;
        for (double v : input) error += Math.abs(v - mean);
        return error / input.length;
    }
}

