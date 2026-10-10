package org.ivanexe.commands;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.ivanexe.servers.IServer;
import org.ivanexe.states.GlobalState;
import org.ivanexe.states.ServerState;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Map;
import org.ivanexe.responses.ResponsePicker;

import java.net.URI;
import java.net.http.HttpRequest;


import static org.ivanexe.DiscordBot.*;

public class Stop implements ICommand{

    private final Status StatusUpdate;
    private final Map<String, Object> body = Map.of(
            "waittime", 5,
            "message", "Server will shutdown in 5 seconds");
    //private final IServer server;
    private final Map<String, IServer> servers;
    private final GlobalState globalState;

    public Stop(Status statusUpdate, Map<String, IServer> servers, GlobalState gs){
        this.StatusUpdate = statusUpdate;
        this.globalState = gs;
        this.servers = servers;

    }

    @Override
    public String getName() {
        return "stop";
    }

    @Override
    public String getDescription() {
        return "Stop server";
    }

    @Override
    public void execSlash(SlashCommandInteractionEvent event) {

        OptionMapping option = event.getOption("target");
        if(option == null){
            event.reply("Null option!").queue();
            return;
        }
        String game = option.getAsString();
        IServer server = servers.get(game);

        if(!server.setState(ServerState.ONLINE, ServerState.STOPPING)){
            event.reply("Not hosting that at the moment!").queue();
            return;
        }
        if(!globalState.claim(game)){
            event.reply("Busy, try again in a sec!").queue();
            server.setState(ServerState.STOPPING, ServerState.ONLINE);
        }else{
            //setState(false);
            //event.reply("Stopping...").queue();
            /* logic will go here */
            /*
            OptionMapping option = event.getOption("target");
            if(option == null){
                event.reply("null option!!").queue();
                return;
            }
             */

            StatusUpdate.clearStatus(event.getChannel());
            event.replyEmbeds(StatusUpdate.buildStatusEmbed(ResponsePicker.getStopPhrase(game))).queue();


            // Convert to thenRunAsync if problems arise
            server.shutdown()
                    .exceptionally(ex -> {
                        event.getChannel().sendMessage("UhOh shutdown failed with: " + ex.getMessage()).queue();
                        return null;
                    })
                    .thenRun(() -> {
                        StatusUpdate.sendOrEdit(event, game);
                        globalState.release(game);
                    });





            //StatusUpdate.execSlash(event);
        }
    }

}
