package org.ivanexe.servers;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

import java.util.concurrent.CompletableFuture;

public class Valserver implements IServer{
    @Override
    public void start(SlashCommandInteractionEvent event) {

    }

    @Override
    public CompletableFuture<Void> shutdown() {
        return null;
    }

    @Override
    public void save() {

    }
}
