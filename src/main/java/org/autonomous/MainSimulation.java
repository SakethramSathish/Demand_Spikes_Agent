package org.autonomous;

import org.autonomous.agent.AutonomousAgent;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.*;
import org.cloudsimplus.brokers.*;
import org.cloudsimplus.hosts.*;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.vms.*;

import java.util.*;

public class MainSimulation {

    public static void main(String[] args) {
        CloudSimPlus sim = new CloudSimPlus();

        sim.terminateAt(751); // Let it run a bit longer

        // 1. Host with 12 Cores (PEs) to ensure all VMs fit
        Host host = new HostSimple(32000, 20000, 1000000,
                List.of(
                        new PeSimple(1000), new PeSimple(1000), new PeSimple(1000), new PeSimple(1000),
                        new PeSimple(1000), new PeSimple(1000), new PeSimple(1000), new PeSimple(1000),
                        new PeSimple(1000), new PeSimple(1000), new PeSimple(1000), new PeSimple(1000)
                )
        );

        new DatacenterSimple(sim, List.of(host));
        DatacenterBroker broker = new DatacenterBrokerSimple(sim);

        // 2. Submit only ONE list of VMs (Each VM gets 2 Cores)
        List<Vm> vmList = List.of(
                new VmSimple(1000, 2),
                new VmSimple(1000, 2)
        );
        broker.submitVmList(vmList);

        List<Cloudlet> cloudletList = new ArrayList<>();
        for(int i=0; i<10; i++) {
            // Create many heavy tasks
            Cloudlet c = new CloudletSimple(150000, 2);
            cloudletList.add(c);
        }
        broker.submitCloudletList(cloudletList);

        AutonomousAgent agent = new AutonomousAgent(broker);

        // 4. Monitoring Logic
        sim.addOnClockTickListener(e -> {
            // Change 'vmList' to 'activeVms' here to avoid the conflict
            List<Vm> activeVms = broker.getVmCreatedList();
            List<double[]> metrics = new ArrayList<>();

            for (Vm vm : activeVms) {
                double[] m = MetricMonitor.collect(vm);

                // Safety Filter to kill the NaN
                for (int i = 0; i < m.length; i++) {
                    if (Double.isNaN(m[i])) m[i] = 0.0;
                }

                metrics.add(m);
                double score = agent.getPredictor().predict(m);
                CSVLogger.log((int) sim.clock(), (int) vm.getId(), m[0], m[1], m[2], score);
            }
            // Update this line to use 'activeVms' too
            agent.decide(metrics, activeVms, (int) sim.clock());
        });

        sim.start();
    }
}