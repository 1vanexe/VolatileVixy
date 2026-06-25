package org.ivanexe.servers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.commands.Status;
import org.ivanexe.states.ServerState;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.Map;

public class PalServer implements IServer{
    private final ObjectMapper jsonRequest = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();
    private final Status statusUpdate;
    private static final String AUTH = "Basic " + Base64.getEncoder()
            .encodeToString("admin:Monekey".getBytes());

    private final ProcessBuilder save = new ProcessBuilder(
            "C:\\STEAMcmd\\steamcmd\\steamcmd.exe",
            "+force_install_dir", "C:\\testpalserver\\",
            "+login", "anonymous",
            "+appd_update" , "2394010", "validate",
            "+quit");


    public PalServer(Status statusUpdate){
        this.statusUpdate = statusUpdate;
    }
    @Override
    public void start(SlashCommandInteractionEvent event) {
        // Configuring Processes
        String steamCMD = "C:\\STEAMcmd\\steamcmd\\steamcmd.exe";
        String serverFolder = "C:\\testpalserver\\";
        String bypass = "C:\\testpalserver\\Pal\\Binaries\\Win64\\";


        ProcessBuilder update = new ProcessBuilder(
                steamCMD,
                "+force_install_dir", serverFolder,
                "+login", "anonymous",
                "+app_update" , "2394010", "validate",
                "+quit");
        update.redirectErrorStream(true);
        ProcessBuilder launch = new ProcessBuilder("cmd.exe","/c",
                bypass+"PalServer-Win64-Shipping-Cmd.exe", "-stdout",
                "-port=8212", "-players=32",
                "-log", "-nosteam","-useperfthreads",
                "-NoAsyncLoadingThread", "-UseMultithreadForDS"
        );
        launch.directory(new File(bypass));
        launch.redirectErrorStream(true);


        try {
            Process t1 = update.start();
            new Thread(() -> {
                try {
                    int exit = t1.waitFor();
                    System.out.println("Exited with " + exit);
                    Process t2 = launch.start();
                    try(BufferedReader reader = new BufferedReader(new InputStreamReader(t2.getInputStream()))){
                        String line;
                        while((line = reader.readLine()) != null){
                            if(line.contains("Setting")){
                                System.out.println("found");
                                ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                                statusUpdate.sendOrEdit(event);
                                break;
                            }
                            System.out.println(line);
                        }
                        System.out.println("Broke out of while");
                    }

                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }).start();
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
                    if(response.statusCode() == 401){
                        throw new RuntimeException("Save failed, auth");
                    }else if(response.statusCode() == 400){
                        throw new RuntimeException("Save failed, request error");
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
                .header("Authorization", AUTH)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

    }

    public HttpRequest stopRequestBuilder() throws JsonProcessingException {
        Map<String, Object> body = Map.of(
                "waittime", 10,
                "message", "Vixy: Saving and exiting!"
        );

        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8212/v1/api/shutdown"))
                .header("Authorization", AUTH)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonRequest.writeValueAsString(body)))
                .build();
    }
}
