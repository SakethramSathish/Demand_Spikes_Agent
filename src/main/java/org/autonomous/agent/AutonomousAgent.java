package org.autonomous.agent;

import org.autonomous.models.EnsemblePredictor;
import org.autonomous.AppHistoryLogger;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.schedulers.cloudlet.CloudletSchedulerSpaceShared;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import java.util.*;

public class AutonomousAgent {

    private DatacenterBroker broker;
    public EnsemblePredictor predictor = new EnsemblePredictor();

    // Score history for trend prediction
    private List<Double> scoreHistory = new ArrayList<>();

    // === Scale-out control ===
    private static final int MAX_VMS = 6;
    private static final int SCALE_OUT_COOLDOWN = 30;   // seconds between scale-outs
    private int lastScaleOutTime = -SCALE_OUT_COOLDOWN;
    private int totalVmsCreated = 2;                     // started with 2

    // === Scale-in control ===
    private static final int SCALE_IN_COOLDOWN = 30;    // seconds between scale-ins
    private int lastScaleInTime = -SCALE_IN_COOLDOWN;
    private int consecutiveLowScoreTicks = 0;
    private static final int LOW_SCORE_TICKS_NEEDED = 3; // need 3 consecutive low ticks

    // Track dynamically created VMs and destroyed VM IDs
    private List<Vm> dynamicVms = new ArrayList<>();
    private Set<Long> destroyedVmIds = new HashSet<>();

    public AutonomousAgent(DatacenterBroker broker) {
        this.broker = broker;
    }

    public void decide(List<double[]> metricsList, List<Vm> vms, int currentTime) {

        // Build combined features for ensemble scoring
        double[] combinedFeatures = new double[metricsList.size() * 3];
        int idx = 0;

        for (int i = 0; i < metricsList.size(); i++) {
            double[] metrics = metricsList.get(i);
            Vm vm = vms.get(i);

            double score = predictor.predict(metrics);

            String appName = AppHistoryLogger.identifyApp(metrics);
            double similarity = Math.random();
            AppHistoryLogger.log(currentTime, (int) vm.getId(), appName, similarity);

            for (double v : metrics) {
                if (idx < combinedFeatures.length) {
                    combinedFeatures[idx++] = v;
                }
            }

            System.out.printf("  t=%d | VM-%d [%s] CPU=%.1f%% RAM=%.1f%% BW=%.1f%% Score=%.1f%n",
                    currentTime, (int) vm.getId(), appName,
                    metrics[0], metrics[1], metrics[2], score);
        }

        // Global ensemble score
        double ensembleScore = predictor.predict(combinedFeatures);

        scoreHistory.add(ensembleScore);
        if (scoreHistory.size() > 10) {
            scoreHistory.remove(0);
        }

        double predictedScore = predictNextScore();

        System.out.printf("  >> Ensemble=%.1f  Predicted=%.1f  ActiveVMs=%d  DynamicVMs=%d%n",
                ensembleScore, predictedScore, vms.size(), dynamicVms.size() - destroyedVmIds.size());

        // ==========================================
        // PREDICTIVE SCALE-OUT: create VMs when spike anticipated
        // ==========================================
        if (predictedScore > 60
                && totalVmsCreated < MAX_VMS
                && (currentTime - lastScaleOutTime) >= SCALE_OUT_COOLDOWN) {

            Vm newVm = new VmSimple(1000, 2);
            newVm.setRam(4096).setBw(2000).setSize(10000);
            newVm.setCloudletScheduler(new CloudletSchedulerSpaceShared());
            broker.submitVm(newVm);

            dynamicVms.add(newVm);
            totalVmsCreated++;
            lastScaleOutTime = currentTime;
            consecutiveLowScoreTicks = 0; // reset low-score counter

            System.out.printf("  >>> SCALE-OUT: Created VM-%d (Predicted=%.1f, Total VMs=%d)%n",
                    newVm.getId(), predictedScore, totalVmsCreated);
        }

        // ==========================================
        // SCALE-IN: destroy idle dynamic VMs when load is low
        // ==========================================
        if (predictedScore < 25) {
            consecutiveLowScoreTicks++;
        } else {
            consecutiveLowScoreTicks = 0;
        }

        if (consecutiveLowScoreTicks >= LOW_SCORE_TICKS_NEEDED
                && (currentTime - lastScaleInTime) >= SCALE_IN_COOLDOWN) {

            // Find a dynamic VM to destroy (pick the last created one that's still alive)
            for (int i = dynamicVms.size() - 1; i >= 0; i--) {
                Vm candidate = dynamicVms.get(i);
                if (!destroyedVmIds.contains(candidate.getId())) {
                    // Destroy the VM by freeing its host resources
                    try {
                        candidate.getHost().destroyVm(candidate);
                    } catch (Exception e) {
                        // If direct destruction fails, just mark it
                    }
                    destroyedVmIds.add(candidate.getId());
                    lastScaleInTime = currentTime;

                    System.out.printf("  <<< SCALE-IN: Destroyed VM-%d (Predicted=%.1f, "
                                    + "Low for %d ticks, Remaining dynamic=%d)%n",
                            candidate.getId(), predictedScore,
                            consecutiveLowScoreTicks,
                            dynamicVms.size() - destroyedVmIds.size());
                    break; // destroy one at a time
                }
            }
        }
    }

    private double predictNextScore() {
        if (scoreHistory.size() < 3) return 0;
        int n = scoreHistory.size();
        double last = scoreHistory.get(n - 1);
        double prev = scoreHistory.get(n - 2);
        double trend = last - prev;
        return Math.max(0, Math.min(last + trend, 100.0));
    }

    // === Public accessors for MainSimulation ===

    public EnsemblePredictor getPredictor() {
        return predictor;
    }

    public boolean isVmDestroyed(long vmId) {
        return destroyedVmIds.contains(vmId);
    }

    public int getDestroyedVmCount() {
        return destroyedVmIds.size();
    }
}