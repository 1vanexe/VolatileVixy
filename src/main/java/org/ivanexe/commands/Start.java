package org.ivanexe.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.ivanexe.servers.IServer;
import org.ivanexe.states.GlobalState;
import org.ivanexe.states.ServerState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import org.ivanexe.responses.ResponsePicker;



public class Start implements ICommand{


    private final Status statusUpdate;
    //private final IServer server;
    private final Map<String, IServer> servers;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final ProcessBuilder pb = new ProcessBuilder("cmd.exe","/c", "start","cmd","/k", "C:\\Users\\Install\\Desktop\\palserver\\server.bat");
    private final GlobalState globalState;
    public Start(Status statusUpdate, Map<String, IServer> servers, GlobalState globalState) {
        this.statusUpdate = statusUpdate;
        this.globalState = globalState;
        this.servers = servers;
        ResponsePicker.readVixyRes();
    }

    @Override
    public String getName() {
        return "start";
    }

    @Override
    public String getDescription() {
        return "Start server with current settings";
    }

    @Override
    public void execSlash(SlashCommandInteractionEvent event) {

        OptionMapping option = event.getOption("target");
        String game = "";
        if(option != null){
            game = option.getAsString();
        }
        if(!("palworld".equals(game) || "valheim".equals(game))){
            event.reply("Not available yet...").queue();
            return;
        }
        IServer server = servers.get(game);

        /* Old checker
        if(!ServerState.setState(ServerState.OFFLINE, ServerState.STARTING)){
            event.reply("Already " + ServerState.getState().name().toLowerCase() + "!").queue();
            return;
        }
         */

        if(!server.setState(ServerState.OFFLINE, ServerState.STARTING)){
            event.reply("Already " + server.getState().name().toLowerCase() + "!").queue();
            return;
        }

        if(!globalState.claim(game)){
            event.reply("I'm busy atm!").queue();
            server.setState(ServerState.STARTING, ServerState.OFFLINE);
            return;
        }



        /* Logic code will go here! */
        statusUpdate.clearStatus(event.getChannel());
        event.replyEmbeds(statusUpdate.buildStatusEmbed(ResponsePicker.getStartPhrase())).queue();

        server.start(event);
        //servers.get(option.getAsString()).start(event);

        /* Old trigger for testing *
        scheduler.schedule(
                () -> { ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                        statusUpdate.sendOrEdit(event);
                        },5, TimeUnit.SECONDS

        ); */

    }

}
