package org.ivanexe.servers;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.states.ServerState;

import java.util.concurrent.CompletableFuture;

public interface IServer {

    boolean setState(ServerState expected, ServerState next);
    ServerState getState();
    void start(SlashCommandInteractionEvent event);
    CompletableFuture<Void> shutdown();
    void save();

}
