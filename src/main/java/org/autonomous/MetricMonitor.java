package org.autonomous;

import org.cloudsimplus.vms.Vm;

public class MetricMonitor {

    public static double[] collect(Vm vm) {
        // Use current/instantaneous utilization rather than lifetime mean
        // getCpuPercentUtilization() returns the current CPU utilization (0.0 to 1.0)
        double cpu = vm.getCpuPercentUtilization() * 100;

        // RAM and BW: getPercentUtilization() returns current allocated percentage
        double ram = vm.getRam().getPercentUtilization() * 100;
        double bw = vm.getBw().getPercentUtilization() * 100;

        // Safety: replace NaN with 0
        cpu = Double.isNaN(cpu) ? 0.0 : cpu;
        ram = Double.isNaN(ram) ? 0.0 : ram;
        bw = Double.isNaN(bw) ? 0.0 : bw;

        // Clamp to [0, 100]
        cpu = Math.max(0, Math.min(100, cpu));
        ram = Math.max(0, Math.min(100, ram));
        bw = Math.max(0, Math.min(100, bw));

        return new double[] { cpu, ram, bw };
    }
}