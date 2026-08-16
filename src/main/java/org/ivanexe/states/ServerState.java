package org.ivanexe.states;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public enum ServerState {
    OFFLINE, STARTING, ONLINE, STOPPING;

    private static final AtomicReference<ServerState> currState = new AtomicReference<>(OFFLINE);
    private static volatile String difficulty = "Normal";
    //private static volatile String memFree = "n/a";
    private static final Path MEM_FILE = Path.of("/proc/meminfo");

    public static ServerState getState(){
        return currState.get();
    }
    public static boolean setState(ServerState expected, ServerState next){
        return currState.compareAndSet(expected,next);
    }

    public static String getDifficulty(){
        return difficulty;
    }

    public static void setDifficulty(String newdiff){
        difficulty = newdiff;
    }

    public static String getMemFree() {
        try{
            List<String> lines = Files.readAllLines(MEM_FILE);

            long total = 0;
            long available = 0;
            long used = 0;

            for(String line : lines){
                if(line.startsWith("MemTotal:")){
                    String[] parts = line.split("\\s+");
                    total = Long.parseLong(parts[1]);
                } else if
                (line.startsWith("MemAvailable:")){
                    String[] parts = line.split("\\s+");
                    available = Long.parseLong(parts[1]);
                }
            }

            used = total - available;
            double usedGb = used / 1000000.0;
            int totalGb = (int) (total / 1000000);

            DecimalFormat df = new DecimalFormat("#.0");
            String usedStr = df.format(usedGb);
            String totalStr = df.format(totalGb);

            StringBuilder sb = new StringBuilder(24);
            sb.append(usedStr).append("/").append(totalStr).append("Gb");

            //ServerState.setMemFree(sb.toString());
            return sb.toString();

        } catch(Exception e){
            System.out.println("Failed mem update: " + e.getMessage());
            return "n/a";
        }
    }

    /*
    public static void setMemFree(String memFree) {
        ServerState.memFree = memFree;
    }
     */
}
