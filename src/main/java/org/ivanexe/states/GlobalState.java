package org.ivanexe.states;

import java.util.concurrent.atomic.AtomicReference;

public class GlobalState {
    private final AtomicReference<String> busyWith= new AtomicReference<>(null);

    public boolean claim(String game){
        return busyWith.compareAndSet(null,game.intern());
    }

    public void release(String game){
        busyWith.compareAndSet(game.intern(), null);
    }

}
