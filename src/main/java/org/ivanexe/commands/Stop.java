package org.ivanexe.commands;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.servers.IServer;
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
    private final IServer server;

    public Stop(Status statusUpdate, IServer palServer){
        this.StatusUpdate = statusUpdate;
        this.server = palServer;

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
        if(!ServerState.setState(ServerState.ONLINE, ServerState.STOPPING)){
            event.reply("Not hosting at the moment!").queue();
        }else{
            //setState(false);
            //event.reply("Stopping...").queue();
            /* logic will go here */
            StatusUpdate.clearStatus(event.getChannel());
            event.replyEmbeds(StatusUpdate.buildStatusEmbed(ResponsePicker.getStopPhrase())).queue();


            // Convert to thenRunAsync if problems arise
            server.shutdown()
                    .exceptionally(ex -> {
                        event.getChannel().sendMessage("UhOh shutdown failed with: " + ex.getMessage()).queue();
                        return null;
                    })
                    .thenRun(() -> {
                        StatusUpdate.sendOrEdit(event);
                    });





            //StatusUpdate.execSlash(event);
        }
    }

}
