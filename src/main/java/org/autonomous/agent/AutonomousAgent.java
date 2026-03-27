package org.autonomous.agent;

import org.autonomous.models.EnsemblePredictor;
import org.autonomous.AppHistoryLogger;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import java.util.*;

public class AutonomousAgent {

    private DatacenterBroker broker;
    public EnsemblePredictor predictor = new EnsemblePredictor();

    // Store history of scores
    private List<Double> scoreHistory = new ArrayList<>();

    public AutonomousAgent(DatacenterBroker broker) {
        this.broker = broker;
    }

    public void decide(List<double[]> metricsList, List<Vm> vms, int currentTime) {

        double[] combinedFeatures = new double[metricsList.size() * 3];
        int idx = 0;

        for (int i = 0; i < metricsList.size(); i++) {
            double[] metrics = metricsList.get(i);
            Vm vm = vms.get(i);

            // Predict spike for each VM
            double score = predictor.predict(metrics);

            // Identify application (still simulated)
            String appName = AppHistoryLogger.identifyApp(metrics);
            double similarity = Math.random();
            AppHistoryLogger.log(currentTime, (int) vm.getId(), appName, similarity);

            // Fill combined array
            for (double v : metrics) {
                combinedFeatures[idx++] = v;
            }

            System.out.println("Time: " + currentTime +
                    " | VM-" + vm.getId() +
                    " [" + appName + "] Spike Score: " +
                    String.format("%.2f", score));
        }

        // Global score
        double ensembleScore = predictor.predict(combinedFeatures);

        // Store history
        scoreHistory.add(ensembleScore);
        if (scoreHistory.size() > 10) {
            scoreHistory.remove(0);
        }

        // Predict future spike
        double predictedScore = predictNextScore();

        System.out.println("Predicted Next Score: " + predictedScore);

        // PREDICTIVE SCALING (instead of reactive)
        if (predictedScore > 60) {
            Vm newVm = new VmSimple(2000, 2);
            broker.submitVm(newVm);

            System.out.println(">>> PREDICTIVE SCALE-OUT triggered (Predicted Score: "
                    + String.format("%.2f", predictedScore) + ")");
        }
    }

    // Simple ML prediction (trend-based)
    private double predictNextScore() {
        if (scoreHistory.size() < 3) return 0;

        int n = scoreHistory.size();

        double last = scoreHistory.get(n - 1);
        double prev = scoreHistory.get(n - 2);

        double trend = last - prev;

        return Math.min(last + trend, 100.0); // cap at 100
    }

    public EnsemblePredictor getPredictor() {
        return predictor;
    }
}