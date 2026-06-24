package org.ivanexe.servers;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

import java.util.concurrent.CompletableFuture;

public interface IServer {

    void start(SlashCommandInteractionEvent event);
    CompletableFuture<Void> shutdown();
    void save();

}
