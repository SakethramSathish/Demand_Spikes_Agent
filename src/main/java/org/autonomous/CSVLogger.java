package org.autonomous;

import java.io.FileWriter;

public class CSVLogger {

    private static FileWriter writer;

    static {
        try {
            writer = new FileWriter("metrics.csv");
            writer.write("Time,VM,CPU,RAM,BW,EnsembleScore\n");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void log(int time, int vm, double cpu, double ram, double bw, double score) {
        try {
            writer.write(time + "," + vm + "," + cpu + "," + ram + "," + bw + "," + score + "\n");
            writer.flush();
        } catch (Exception e) {}
    }
}
