package org.ivanexe.servers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.commands.Status;
import org.ivanexe.states.ServerState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.Map;

public class PalServer implements IServer{
    private final ObjectMapper jsonRequest = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();
    private final Status statusUpdate;

    private final ProcessBuilder save = new ProcessBuilder(
            "C:\\STEAMcmd\\steamcmd\\steamcmd.exe",
            "+force_install_dir", "C:\\testpalserver\\",
            "+login", "anonymous",
            "+appd_update" , "2394010", "validate",
            "+quit");
    private final ProcessBuilder launch = new ProcessBuilder(

    );


    public PalServer(Status statusUpdate){
        this.statusUpdate = statusUpdate;
    }
    @Override
    public void start(SlashCommandInteractionEvent event) {
        // Configuring Processes
        String steamCMD = "C:\\STEAMcmd\\steamcmd\\steamcmd.exe";
        String serverFolder = "C:\\testpalserver\\";


        ProcessBuilder update = new ProcessBuilder(
                steamCMD,
                "+force_install_dir", serverFolder,
                "+login", "anonymous",
                "+app_update" , "2394010", "validate",
                "+quit");
        ProcessBuilder launch = new ProcessBuilder(
                serverFolder+"Palserver.exe",
                "-port=8212", "-players=32",
                "-log", "-nosteam","-useperfthreads",
                "-NoAsyncLoadingThread", "-UseMultithreadForDS"
        );

        try {
            Process t1 = save.start();
            new Thread(() -> {
                try {
                    t1.waitFor();
                    Process t2 = launch.start();
                    try(BufferedReader reader = new BufferedReader(new InputStreamReader(t2.getInputStream()))){
                        String line;
                        while((line = reader.readLine()) != null){
                            if(line.contains("Setting breakpad minidump")){
                                ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                                statusUpdate.sendOrEdit(event);
                                break;
                            }
                        }
                    }

                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }


    // Multistep asynchronous request
    // Returns the chain
    @Override
    public CompletableFuture<Void> shutdown() {
        HttpRequest saveRequest, stopRequest;

        try {
            saveRequest = saveRequestBuilder();
            stopRequest = stopRequestBuilder();
        } catch( Exception e){
            throw new RuntimeException("Unable to make build request");
        }

        return client.sendAsync(saveRequest, HttpResponse.BodyHandlers.ofString())
                .thenCompose(response -> {
                    if(response.statusCode() != 200){
                        throw new RuntimeException("Save failed");
                    }
                    return client.sendAsync(stopRequest, HttpResponse.BodyHandlers.ofString());

                }).thenAccept(response -> {
                    ServerState.setState(ServerState.STOPPING, ServerState.OFFLINE);
                });

    }

    @Override
    public void save() {

    }



    public HttpRequest saveRequestBuilder(){
        // body not needed
        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8212/v1/api/save"))
                .header("Authorization", "Monekey")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

    }

    public HttpRequest stopRequestBuilder() throws JsonProcessingException {
        Map<String, Object> body = Map.of(
                "waittime", 5,
                "message", "Vixy: Saving and exiting!"
        );

        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8212/v1/api/shutdown"))
                .header("Authorization", "Monekey")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonRequest.writeValueAsString(body)))
                .build();
    }
}
