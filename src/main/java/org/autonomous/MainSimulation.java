package org.autonomous;

import org.autonomous.agent.AutonomousAgent;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.*;
import org.cloudsimplus.brokers.*;
import org.cloudsimplus.hosts.*;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.schedulers.cloudlet.CloudletSchedulerSpaceShared;
import org.cloudsimplus.utilizationmodels.UtilizationModelDynamic;
import org.cloudsimplus.utilizationmodels.UtilizationModelFull;
import org.cloudsimplus.vms.*;

import java.util.*;

public class MainSimulation {

    /*
     * Compact simulation (~300s) demonstrating the full lifecycle:
     *   1. VMs created
     *   2. Load ramps up → heavy spike anticipated
     *   3. Agent creates new VMs (scale-out)
     *   4. Load drops → agent destroys idle VMs (scale-in)
     *   5. All cloudlets finish → simulation ends cleanly
     *
     * SpaceShared: each VM has 2 PEs, each cloudlet uses 1 PE.
     * So max 2 cloudlets run concurrently per VM. Extras queue.
     * A cloudlet of 15000 MI at 1000 MIPS = 15s to finish.
     */
    private static final double[][] WORKLOAD_PHASES = {
        // Phase 1: Warm-up (t=0–50) — 1 light cloudlet per burst
        {  0,  50,  1, 12000, 0.08},
        // Phase 2: Ramp-up (t=50–110) — 2 cloudlets, more RAM
        { 50, 110,  2, 15000, 0.18},
        // Phase 3: HEAVY SPIKE (t=110–170) — 4 cloudlets, high RAM → triggers scale-out
        {110, 170,  4, 18000, 0.30},
        // Phase 4: Cool-down (t=170–230) — NO injection, queue drains → triggers scale-in
        //   (handled by gap in array — injectWorkload prints "draining")
        // Phase 5: Light recovery (t=230–270) — 1 small cloudlet
        {230, 270,  1, 10000, 0.06},
        // Phase 6: Final wind-down (t=270+) — nothing, everything finishes
    };

    private static final double BURST_INTERVAL = 20.0;
    private static double lastBurstTime = -BURST_INTERVAL;

    public static void main(String[] args) {
        CloudSimPlus sim = new CloudSimPlus();
        sim.terminateAt(320); // enough time for everything to complete

        // Host: 12 cores × 2000 MIPS each, 64 GB RAM
        Host host = new HostSimple(65536, 40000, 2000000,
                List.of(
                        new PeSimple(2000), new PeSimple(2000), new PeSimple(2000), new PeSimple(2000),
                        new PeSimple(2000), new PeSimple(2000), new PeSimple(2000), new PeSimple(2000),
                        new PeSimple(2000), new PeSimple(2000), new PeSimple(2000), new PeSimple(2000)
                )
        );

        DatacenterSimple dc = new DatacenterSimple(sim, List.of(host));
        dc.setSchedulingInterval(5);

        DatacenterBroker broker = new DatacenterBrokerSimple(sim);

        // Initial 2 VMs with SpaceShared scheduling
        Vm vm0 = new VmSimple(1000, 2);
        vm0.setRam(4096).setBw(2000).setSize(10000);
        vm0.setCloudletScheduler(new CloudletSchedulerSpaceShared());

        Vm vm1 = new VmSimple(1000, 2);
        vm1.setRam(4096).setBw(2000).setSize(10000);
        vm1.setCloudletScheduler(new CloudletSchedulerSpaceShared());

        broker.submitVmList(List.of(vm0, vm1));
        System.out.println(">>> INITIAL: Created 2 VMs (VM-0, VM-1)");

        // Seed: 2 initial cloudlets
        broker.submitCloudletList(createCloudletBatch(2, 10000, 0.06, 0.04));

        AutonomousAgent agent = new AutonomousAgent(broker);

        sim.addOnClockTickListener(e -> {
            double clock = sim.clock();

            // Inject new cloudlets at each burst interval
            if (clock - lastBurstTime >= BURST_INTERVAL) {
                lastBurstTime = clock;
                injectWorkload(broker, clock);
            }

            // Collect metrics only for active (non-destroyed) VMs
            List<Vm> activeVms = broker.getVmCreatedList();
            List<Vm> aliveVms = new ArrayList<>();
            List<double[]> metrics = new ArrayList<>();

            for (Vm vm : activeVms) {
                // Skip VMs that the agent has destroyed
                if (agent.isVmDestroyed(vm.getId())) continue;

                double[] m = MetricMonitor.collect(vm);
                for (int i = 0; i < m.length; i++) {
                    if (Double.isNaN(m[i])) m[i] = 0.0;
                }
                aliveVms.add(vm);
                metrics.add(m);

                double score = agent.getPredictor().predict(m);
                CSVLogger.log((int) clock, (int) vm.getId(), m[0], m[1], m[2], score);
            }

            if (!aliveVms.isEmpty()) {
                agent.decide(metrics, aliveVms, (int) clock);
            }
        });

        sim.start();

        // Final summary
        System.out.println("\n========================================");
        System.out.println("=== SIMULATION COMPLETE ===");
        System.out.println("========================================");
        System.out.println("Total VMs created during simulation: " + broker.getVmCreatedList().size());
        System.out.println("VMs destroyed (scale-in): " + agent.getDestroyedVmCount());
        System.out.println("Total Cloudlets submitted: " + broker.getCloudletSubmittedList().size());

        long finished = broker.getCloudletFinishedList().size();
        System.out.println("Cloudlets finished: " + finished);
        System.out.println("========================================");
    }

    private static void injectWorkload(DatacenterBroker broker, double clock) {
        for (double[] phase : WORKLOAD_PHASES) {
            double start = phase[0], end = phase[1];
            int count   = (int) phase[2];
            long length = (long) phase[3];
            double ramU = phase[4];

            if (clock >= start && clock < end) {
                Random rand = new Random();
                int actualCount = Math.max(1, count + rand.nextInt(3) - 1);
                long actualLen  = Math.max(5000, length + (long)(rand.nextGaussian() * length * 0.1));
                double bwU      = Math.min(ramU * 0.6 + rand.nextDouble() * 0.03, 0.25);

                broker.submitCloudletList(createCloudletBatch(actualCount, actualLen, ramU, bwU));

                System.out.printf("[t=%.0f] INJECT: %d cloudlets (len=%d, ram=%.0f%%, bw=%.0f%%)%n",
                        clock, actualCount, actualLen, ramU * 100, bwU * 100);
                return;
            }
        }
        System.out.printf("[t=%.0f] No active phase — VMs draining queued work%n", clock);
    }

    private static List<Cloudlet> createCloudletBatch(int count, long length, double ramUtil, double bwUtil) {
        List<Cloudlet> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            CloudletSimple c = new CloudletSimple(length, 1); // 1 PE per cloudlet
            c.setUtilizationModelCpu(new UtilizationModelFull());
            c.setUtilizationModelRam(new UtilizationModelDynamic(ramUtil));
            c.setUtilizationModelBw(new UtilizationModelDynamic(bwUtil));
            list.add(c);
        }
        return list;
    }
}