package org.autonomous;

import java.io.FileWriter;
import java.util.*;

public class AppHistoryLogger {

    private static FileWriter writer;
    private static Map<Integer, String> lastAppMap = new HashMap<>();

    static {
        try {
            writer = new FileWriter("app_history.csv");
            writer.write("Time,VM,CurrentApp,SimilarityScore\n");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Log historical applications and similarity score
    public static void log(int time, int vm, String appName, double similarity) {
        try {
            writer.write(time + "," + vm + "," + appName + "," + similarity + "\n");
            writer.flush();
            lastAppMap.put(vm, appName);
        } catch (Exception e) {}
    }

    // Dummy identification: match metrics to historical app
    public static String identifyApp(double[] metrics) {
        // For demonstration, pick a random app
        String[] apps = {"WebServer", "DB", "BatchJob", "AI_Training"};
        Random r = new Random();
        return apps[r.nextInt(apps.length)];
    }
}
