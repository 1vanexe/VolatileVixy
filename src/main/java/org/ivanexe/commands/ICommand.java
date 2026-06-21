package org.ivanexe.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public interface ICommand {
    // Central command interface
    String getName();
    String getDescription();
    void execSlash(SlashCommandInteractionEvent event);
}
