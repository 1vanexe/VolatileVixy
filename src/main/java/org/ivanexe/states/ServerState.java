package org.ivanexe.states;

import java.util.concurrent.atomic.AtomicReference;

public enum ServerState {
    OFFLINE, STARTING, ONLINE, STOPPING;

    private static final AtomicReference<ServerState> currState = new AtomicReference<>(OFFLINE);
    private static volatile String difficulty = "Normal";
    private static volatile String memFree = "n/a";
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
        return memFree;
    }

    public static void setMemFree(String memFree) {
        ServerState.memFree = memFree;
    }
}
