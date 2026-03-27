package org.autonomous.models;

public class EnsemblePredictor {

    AutoencoderModel ae = new AutoencoderModel();
    KMeansModel km = new KMeansModel();
    AnomalyModel am = new AnomalyModel();

    public double predict(double[] features) {

        // Safety checks
        if (features == null || features.length == 0) return 0.0;

        double sum = 0;
        for (double f : features) {
            if (Double.isNaN(f)) return 0.0;
            sum += f;
        }

        if (sum < 1.0) return 0.0;

        // Individual model outputs
        double aeScore = ae.score(features);          // usually small (0–10 range)
        int kmCluster = km.predict(features);         // 0, 1, 2
        boolean isAnomaly = am.detect(features);      // true/false

        // Normalize each component
        double aeNormalized = Math.min(aeScore * 10.0, 30.0);   // max 30
        double kmNormalized = kmCluster * 20.0;                 // 0, 20, 40
        double anomalyNormalized = isAnomaly ? 30.0 : 0.0;      // 0 or 30

        // Final ensemble score
        double score = aeNormalized + kmNormalized + anomalyNormalized;

        // Clamp between 0–100
        return Math.min(score, 100.0);
    }
}