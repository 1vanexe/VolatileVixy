package org.ivanexe.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.ivanexe.states.ServerState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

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
        if(option == null){
            event.reply("Selection error").queue();
            return;
        }
        String preset = option.getAsString();
        if(ServerState.getState() != ServerState.OFFLINE){
            event.reply("Server must be offline to make changes!").queue();
            return;
        }

        if(preset.equals("normal")){
            preset = "harder";
        }

        Path presetFile = Path.of("/home/steam/palworld-server/Pal/Presets/" + preset + ".ini");
        Path activeIni = Path.of("/home/steam/palworld-server/Pal/Saved/Config/LinuxServer/PalWorldSettings.ini");

        try {
            Files.copy(presetFile, activeIni, StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){
            event.reply("File overwrite failed, nothing changed").queue();
            System.out.println("EXCEPTION:::" + e);
            return;
        }
        event.reply("Difficulty set to " + preset + "!").queue();
        ServerState.setDifficulty(preset);
    }


}
