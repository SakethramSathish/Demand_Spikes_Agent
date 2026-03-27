package org.autonomous;

import org.cloudsimplus.vms.Vm;

public class MetricMonitor {

    public static double[] collect(Vm vm) {
        double cpu = vm.getCpuUtilizationStats().getMean() * 100;
        double ram = vm.getRam().getPercentUtilization() * 100;
        double bw = vm.getBw().getPercentUtilization() * 100;

        // CRITICAL: Check if the library returned NaN (common at start/end of sim)
        cpu = Double.isNaN(cpu) ? 0.0 : cpu;
        ram = Double.isNaN(ram) ? 0.0 : ram;
        bw = Double.isNaN(bw) ? 0.0 : bw;

        return new double[] { cpu, ram, bw };
    }
}