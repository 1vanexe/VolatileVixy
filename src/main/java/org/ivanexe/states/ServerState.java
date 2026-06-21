package org.ivanexe.states;

import java.util.concurrent.atomic.AtomicReference;

public enum ServerState {
    OFFLINE, STARTING, ONLINE, STOPPING;

    private static final AtomicReference<ServerState> currState = new AtomicReference<>(OFFLINE);

    public static ServerState getState(){
        return currState.get();
    }

    public static boolean setState(ServerState expected, ServerState next){
        return currState.compareAndSet(expected,next);
    }
}
