package org.ivanexe.servers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.commands.Status;
import org.ivanexe.config.ConfigManager;
import org.ivanexe.states.GlobalState;
import org.ivanexe.states.ServerState;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.*;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class PalServer implements IServer{
    private final ObjectMapper jsonRequest = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();
    private final Status statusUpdate;
    private ScheduledFuture<?> readyTask;
    private ScheduledFuture<?> monitorTask;
    private int empty_pings = 0;
    private Process serverProcess;
    private static final String AUTH = "Basic " + Base64.getEncoder()
            .encodeToString("admin:Monekey".getBytes());
    /*
    private final ProcessBuilder save = new ProcessBuilder(
            "C:\\STEAMcmd\\steamcmd\\steamcmd.exe",
            "+force_install_dir", "C:\\testpalserver\\",
            "+login", "anonymous",
            "+appd_update" , "2394010", "validate",
            "+quit");
    */
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private static final AtomicReference<ServerState> palstate = new AtomicReference<>(ServerState.OFFLINE);
    private final GlobalState globalState;
    private static final String GAME_KEY = "palworld";


    public PalServer(Status statusUpdate, GlobalState gs){
        this.statusUpdate = statusUpdate;
        this.globalState = gs;
    }

    @Override
    public boolean setState(ServerState expected, ServerState next) {
        return palstate.compareAndSet(expected, next);
    }

    @Override
    public ServerState getState() {
        return palstate.get();
    }

    @Override
    public void start(SlashCommandInteractionEvent event) {
        // Configuring Processes
        String steamCMD = ConfigManager.STEAM_CMD;
        //"C:\\STEAMcmd\\steamcmd\\steamcmd.exe";
        String serverFolder = ConfigManager.PAL_SERVER_PATH;
        //"C:\\testpalserver\\";
        //String bypass = "C:\\testpalserver\\Pal\\Binaries\\Win64\\";
        String executable = serverFolder + "/PalServer.sh";

        ProcessBuilder update = new ProcessBuilder(
                steamCMD,
                "+force_install_dir", serverFolder,
                "+login", "anonymous",
                "+app_update" , "2394010", "validate",
                "+quit");
        update.redirectErrorStream(true);
        // new
        update.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        ProcessBuilder launch = new ProcessBuilder(executable,
                "-port=8212", "-players=32",
                "-useperfthreads",
                "-NoAsyncLoadingThread", "-UseMultithreadForDS"
        );
        launch.directory(new File(serverFolder));
        launch.redirectErrorStream(true);
        // new
        launch.redirectOutput(ProcessBuilder.Redirect.INHERIT);


        try {
            Process t1 = update.start();
            new Thread(() -> {
                try {
                    int exit = t1.waitFor();
                    System.out.println("Exited with " + exit);
                    if(exit != 0){
                        System.out.println("Steam cmd failure");
                        setState(ServerState.STARTING,
                                ServerState.OFFLINE);
                        statusUpdate.sendOrEdit(event, GAME_KEY);
                        return;
                    }
                    serverProcess = launch.start();
                    System.out.println("Server started with PID: " + serverProcess.pid());
                    // Experimental logging thread ignore
                    /*
                    try(BufferedReader reader = new BufferedReader(new InputStreamReader(t2.getInputStream()))){
                        String line;
                        while((line = reader.readLine()) != null){
                            if(line.contains("Setting")){
                                System.out.println("found");
                                //ServerState.setState(ServerState.STARTING, ServerState.ONLINE);
                                statusUpdate.sendOrEdit(event);
                                break;
                            }
                            System.out.println(line);
                        }
                        System.out.println("Broke out of while");
                    }

                     */




                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }

                newPollFirstInstance(event);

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

                }).thenCompose(response -> {
                    if(monitorTask != null){
                        monitorTask.cancel(false);
                        monitorTask = null;
                    }
                    return CompletableFuture.runAsync(() -> {
                        try{
                            Thread.sleep(15000);
                            setState(ServerState.STOPPING, ServerState.OFFLINE);
                        } catch (InterruptedException e){
                            System.out.println("Fatal shutdown thread error");
                            Thread.currentThread().interrupt();
                        }
                    });
                });

    }

    @Override
    public void save() {

    }

    private void monitor(SlashCommandInteractionEvent event){
        monitorTask = scheduler.scheduleWithFixedDelay(() -> {
            try {
                HttpResponse<InputStream> response = client
                        .send(playerRequestBuilder(), HttpResponse.BodyHandlers.ofInputStream());

                //System.out.println("POLLING GOT: " + response.statusCode());
                if(response.statusCode() != 200){
                    monitorTask.cancel(false);
                    return;
                }

                //ObjectMapper mapper = new ObjectMapper();

                //Player[] players = mapper.readValue(response.body(), Player[].class);
                PlayerResponse result = jsonRequest.readValue(response.body(), PlayerResponse.class);
                List<Player> players = result.players();

                //System.out.println("Player length: " + players.size() + "Empty Pings: " + empty_pings);
                if(players.isEmpty()){
                    empty_pings++;
                    if(empty_pings > 1){
                        empty_pings = 0;
                        setState(ServerState.ONLINE, ServerState.STOPPING);
                        //shutdown();
                        shutdown()
                                .thenRun(() -> {
                                    statusUpdate.sendOrEdit(event, GAME_KEY);
                                })
                                .exceptionally(ex -> {
                                    event.getChannel().sendMessage("UhOh shutdown failed with: " + ex.getMessage()).queue();
                                    return null;
                                });

                    }
                }else{
                    empty_pings = 0;
                }

            // IOException | InterruptedException e
            } catch (Exception e ) {
                System.out.println("ABORTING MONITOR");
                monitorTask.cancel(false);
                throw new RuntimeException(e);
            }
        }, 35,360,TimeUnit.SECONDS);



    }


    private void newPollFirstInstance(SlashCommandInteractionEvent event){
        readyTask = scheduler.scheduleWithFixedDelay(() -> {
            try {
                HttpResponse<Void> response = client
                        .send(playerRequestBuilder(), HttpResponse.BodyHandlers.discarding());

                System.out.println("Tried Again! Result: " + response.statusCode());
                if(response.statusCode() == 200){
                    System.out.println("SUCCESSFUL FIRST POLL");
                    setState(ServerState.STARTING, ServerState.ONLINE);
                    statusUpdate.sendOrEdit(event, GAME_KEY);
                    globalState.release("palworld");
                    readyTask.cancel(false);
                    monitor(event);

                }else if(response.statusCode() == 400){
                    System.out.println("NOT READY 400");
                }else if(response.statusCode() == 401){
                    System.out.println("401 unauthorized");
                }


            } catch (IOException e) {
                //throw new RuntimeException(e);
                System.out.println("API NOT READY YET");
            } catch(InterruptedException e){
                System.out.println("Aborting poll");
                readyTask.cancel(false);
            }
        }, 0,3,TimeUnit.SECONDS);

    }





    public HttpRequest saveRequestBuilder(){
        // body not needed
        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8213/v1/api/save"))
                .header("Authorization", AUTH)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

    }

    public HttpRequest stopRequestBuilder() throws JsonProcessingException {
        Map<String, Object> body = Map.of(
                "waittime", 10,
                "message", "Vixy: Saving and exiting!"
        );

        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8213/v1/api/shutdown"))
                .header("Authorization", AUTH)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonRequest.writeValueAsString(body)))
                .build();
    }

    public HttpRequest playerRequestBuilder(){
        return HttpRequest.newBuilder().uri(URI.create("http://localhost:8213/v1/api/players"))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", AUTH)
                .header("Content-Type", "application/json")
                .GET()
                .build();
    }
}
