package org.ivanexe.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.ivanexe.states.ServerState;

import static org.ivanexe.DiscordBot.isRunning;

public class Difficulty implements ICommand{
    @Override
    public String getName() {
        return "difficulty";
    }

    @Override
    public String getDescription() {
        return "Change difficulty";
    }

    @Override
    public void execSlash(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("level");
        if(ServerState.getState() == ServerState.OFFLINE){
            event.reply("Difficulty set to" + option.getAsString() + "! Ready to start!").queue();
            return;
        }

        event.reply("Updated! Make sure to restart to apply changes!").queue();
    }


}
