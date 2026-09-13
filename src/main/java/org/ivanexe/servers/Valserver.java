package org.ivanexe.servers;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.commands.Status;
import org.ivanexe.states.GlobalState;
import org.ivanexe.states.ServerState;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

public class Valserver implements IServer{
    private static final AtomicReference<ServerState> valstate = new AtomicReference<>(ServerState.OFFLINE);
    private final GlobalState globalState;
    public boolean setState(ServerState expected, ServerState next){
        return valstate.compareAndSet(expected, next);
    }
    public ServerState getState(){
        return valstate.get();
    }
    private static Status statusUpdate;

    public Valserver(Status status, GlobalState gs){
        statusUpdate = status;
        this.globalState = gs;
    }
    @Override
    public void start(SlashCommandInteractionEvent event) {

        try{
            new Thread(() -> {
                try {
                    Thread.sleep(9000);
                    if(!setState(ServerState.STARTING, ServerState.ONLINE)){
                        System.out.println("UNEXPECTED STATE");
                    };
                    statusUpdate.sendOrEdit(event);
                    globalState.release("valheim");
                }catch(InterruptedException e){
                    System.out.println("Sleep interrupted!");
                    Thread.currentThread().interrupt();
                }
            }).start();
        }catch(Exception e){
            System.out.println("Simulation error!");
        }

    }

    @Override
    public CompletableFuture<Void> shutdown() {
        return CompletableFuture.runAsync(() -> {
            try{
                Thread.sleep(15000);
                setState(ServerState.STOPPING, ServerState.OFFLINE);
            } catch (InterruptedException e){
                System.out.println("Fatal shutdown thread error");
                Thread.currentThread().interrupt();
            }
        });
    }

    @Override
    public void save() {

    }
}
