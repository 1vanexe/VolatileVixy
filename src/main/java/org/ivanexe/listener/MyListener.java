package org.ivanexe.listener;

import net.dv8tion.jda.api.events.guild.GuildReadyEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.ivanexe.commands.*;
import org.ivanexe.config.ConfigManager;
import org.ivanexe.servers.IServer;
import org.ivanexe.servers.PalServer;
import org.ivanexe.servers.Valserver;
import org.ivanexe.states.GlobalState;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class MyListener extends ListenerAdapter {
    private static final Logger logger = LoggerFactory.getLogger(MyListener.class);

    private static final Map<String, ICommand> commands = new HashMap<>();
    public MyListener(){
        /* Instantiating palserver only
        ** For future expansion: palserver to be multiple IServer Instances
        ** Ex: Map<String, IServer>
        */
        GlobalState globalState = new GlobalState();
        Status updateStatus = new Status();
        Map<String, IServer> servers = new HashMap<>();
        servers.put("valheim", new Valserver(updateStatus, globalState));
        servers.put("palworld", new PalServer(updateStatus, globalState));

        updateStatus.setServers(servers);

        //Status updateStatus = new Status();
        //PalServer palServer = new PalServer(updateStatus);
        commands.put("start", new Start(updateStatus, servers, globalState));
        commands.put("stop", new Stop(updateStatus, servers,globalState));
        commands.put("status", updateStatus);
        commands.put("difficulty", new Difficulty());
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        if(!commands.containsKey(event.getName())){
            return;
        }

        ICommand command = commands.get(event.getName());
        command.execSlash(event);

    }

    /*
    @Override
    public void onReady(@NotNull ReadyEvent event) {
        //super.onReady(event);
        event.getJDA().updateCommands().addCommands(
                Commands.slash("start", "Starts server with current settings"),
                Commands.slash("stop", "Saves and stop server"),
                Commands.slash("status","View latest status and change settings"),
                Commands.slash("difficulty", "Change difficulty")
                        .addOption(OptionType.STRING, "level","standard, harder or soulslike", true))
                // Queue will send the new set of commands to discord,
                // This will override any existing global commands with the new set provided.
                .queue(
                        success -> logger.info("Commands registered successfully"),
                        failure -> logger.error("Failed to register commands", failure));


    }

     */

    @Override
    public void onGuildReady(@NotNull GuildReadyEvent event) {
        OptionData startOption = new OptionData(OptionType.STRING, "target", "Choose game",true)
                .addChoice("palworld", "palworld")
                .addChoice("valheim", "valheim")
                .addChoice("Coming soon...", "future2");
        OptionData difOption = new OptionData(OptionType.STRING, "level", "how hard?", true)
                .addChoice("normal","normal")
                .addChoice("harder", "harder")
                .addChoice("2X Spawn + h","funmode");
        OptionData stopOption = new OptionData(OptionType.STRING, "target", "Choose game", true)
                .addChoice("palworld", "palworld")
                .addChoice("valheim", "valheim");
        event.getGuild().updateCommands().addCommands(
                        Commands.slash("start", "Starts server with current settings")
                                .addOptions(startOption),
                        Commands.slash("stop", "Saves and stop server")
                                .addOptions(stopOption),
                        Commands.slash("status","View latest status and change settings"),
                        Commands.slash("difficulty", "Change difficulty")
                                .addOptions(difOption))
                // Queue will send the new set of commands to discord,
                // This will override any existing global commands with the new set provided.
                .queue(
                        success -> logger.info("Commands registered successfully"),
                        failure -> logger.error("Failed to register commands", failure));

    }
}
