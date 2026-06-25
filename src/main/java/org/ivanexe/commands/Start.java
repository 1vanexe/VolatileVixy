package org.ivanexe.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.ivanexe.servers.IServer;
import org.ivanexe.states.ServerState;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static org.ivanexe.DiscordBot.isRunning;
import static org.ivanexe.DiscordBot.setState;


public class Start implements ICommand{


    private final Status statusUpdate;
    private final IServer server;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final ProcessBuilder pb = new ProcessBuilder("cmd.exe","/c", "start","cmd","/k", "C:\\Users\\Install\\Desktop\\palserver\\server.bat");
    private List<String> phrases;
    private int phraseCount = 0;

    public Start(Status statusUpdate, IServer server) {
        this.statusUpdate = statusUpdate;
        this.server = server;
        readVixyRes();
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
        /*
        if(isRunning()){
            event.reply("Already running!").queue();
            return;
        }
         */

        OptionMapping option = event.getOption("target");
        if(option == null || !"palworld".equals(option.getAsString())){
            event.reply("Not available yet...").queue();
            return;
        }

        if(!ServerState.setState(ServerState.OFFLINE, ServerState.STARTING)){
            event.reply("Already " + ServerState.getState().name().toLowerCase() + "!").queue();
            return;
        }


        //setState(true);
        /* event.reply("Will do once i can!").queue(); */
        /* Logic code will go here! */

        statusUpdate.clearStatus(event.getChannel());
        event.replyEmbeds(statusUpdate.buildStatusEmbed(phrases.get(ThreadLocalRandom.current().nextInt(0,phraseCount)))).queue();

        server.start(event);

        /*
        try{
            Process process = pb.start();
            new Thread(() -> {
                try(BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))){
                    String line;
                    while((line = reader.readLine()) != null){
                        if(line.contains("Setting breakpad minidump")){
                            ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                            statusUpdate.sendOrEdit(event);
                            break;
                        }
                    }

                }catch(Exception bullshit){
                    event.reply("There was an issue starting the server...").queue();

                }


            }).start();
        }catch(Exception ex){
            event.reply("There was an issue starting the worker thread...").queue();
            return;
        }

         */




        // Old trigger for testing
        /*
        scheduler.schedule(
                () -> { ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                        statusUpdate.sendOrEdit(event);
                        },5, TimeUnit.SECONDS

        );
         */


        //statusUpdate.sendOrEdit(event);
        //statusUpdate.execSlash(event);

    }

    private void readVixyRes(){
        try{
            this.phrases = Files.readAllLines(Path.of("vixyres.txt"));
            this.phraseCount = phrases.size();
        }catch(Exception e){
            throw new RuntimeException(e);
        }
    }



}
