package org.ivanexe.servers;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.ivanexe.A2S.A2SQuery;
import org.ivanexe.commands.Status;
import org.ivanexe.config.ConfigManager;
import org.ivanexe.states.GlobalState;
import org.ivanexe.states.ServerState;

import java.io.File;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

public class Valserver implements IServer{
    private static final AtomicReference<ServerState> valstate = new AtomicReference<>(ServerState.OFFLINE);
    private final GlobalState globalState;
    public boolean setState(ServerState expected, ServerState next){
        return valstate.compareAndSet(expected, next);
    }
    public ServerState getState(){
        return valstate.get();
    }
    private static Status statusUpdate;
    private Process serverProcess;
    private ScheduledFuture<?> readyTask;
    private ScheduledFuture<?> monitorTask;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private static final int MAX_READY_ATTEMPTS = 60;
    private static final int GRACEFUL_EXIT_SECONDS = 60;
    private int readyAttempts = 0;
    private int empty_pings = 0;

    private static final String QUERY_HOST = "127.0.0.1";
    private static final int GAME_PORT = 2456;
    private static final int QUERY_PORT = GAME_PORT + 1;
    private static final int QUERY_TIMEOUT_MS = 1500;

    private static final String GAME_KEY = "valheim";


    public Valserver(Status status, GlobalState gs){
        statusUpdate = status;
        this.globalState = gs;
    }
    @Override
    public void start(SlashCommandInteractionEvent event){

        String steamCMD = ConfigManager.STEAM_CMD;
        String serverFolder = ConfigManager.VAL_SERVER_PATH;
        String executable = serverFolder + "/valheim_server.x86_64";

        // Update process
        ProcessBuilder update = new ProcessBuilder(
                steamCMD,
                "+force_install_dir", serverFolder,
                "+login", "anonymous",
                "+app_update" , "896660", "validate",
                "+quit");
        update.redirectErrorStream(true);
        update.redirectOutput(ProcessBuilder.Redirect.INHERIT);

        // Server process
        ProcessBuilder launch = new ProcessBuilder(executable,
                "-nographics",
                "-batchmode",
                "-name", "beans",
                "-port", "2456",
                "-world", "israel",
                "-password", "meowmix",
                "-savedir", System.getProperty("user.home") + "/valsave"
        );

        launch.directory(new File(serverFolder));
        launch.redirectErrorStream(true);
        launch.redirectOutput(ProcessBuilder.Redirect.INHERIT);

        Map<String, String> env = launch.environment();
        env.put("SteamAppId", "892970");
        env.put("LD_LIBRARY_PATH", "./linux64:" + env.getOrDefault("LD_LIBRARY_PATH", ""));

        // Ready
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
                        statusUpdate.sendOrEdit(event);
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


    /*
    @Override
    public void start(SlashCommandInteractionEvent event) {

        try{
            new Thread(() -> {
                try {
                    Thread.sleep(9000);
                    if(!setState(ServerState.STARTING, ServerState.ONLINE)){
                        System.out.println("UNEXPECTED STATE");
                    };
                    statusUpdate.sendOrEdit(event);
                    globalState.release("valheim");
                }catch(InterruptedException e){
                    System.out.println("Sleep interrupted!");
                    Thread.currentThread().interrupt();
                }
            }).start();
        }catch(Exception e){
            System.out.println("Simulation error!");
        }

    }

     */

    @Override
    public CompletableFuture<Void> shutdown() {
        cancel(readyTask);
        readyTask = null;
        cancel(monitorTask);
        monitorTask = null;

        Process process = serverProcess;
        if (process == null || !process.isAlive()) {
            serverProcess = null;
            setState(ServerState.STOPPING, ServerState.OFFLINE);
            return CompletableFuture.completedFuture(null);
        }

        // SIGTERM — Valheim traps this and saves the world before exiting.
        // destroyForcibly() (SIGKILL) would skip the save, so it's only the fallback.
        process.destroy();

        return process.onExit()
                .orTimeout(GRACEFUL_EXIT_SECONDS, TimeUnit.SECONDS)
                .handle((p, ex) -> {
                    if (ex != null) {
                        System.out.println("Valheim didn't exit in " + GRACEFUL_EXIT_SECONDS + "s, forcing");
                        process.destroyForcibly();
                    }
                    serverProcess = null;
                    setState(ServerState.STOPPING, ServerState.OFFLINE);
                    return null;
                });
    }

    @Override
    public void save() {

    }

    private void newPollFirstInstance(SlashCommandInteractionEvent event){
        readyAttempts = 0;
        readyTask = scheduler.scheduleWithFixedDelay(() -> {

            if (++readyAttempts > MAX_READY_ATTEMPTS) {
                System.out.println("Valheim never came up, giving up");
                cancel(readyTask);
                readyTask = null;
                shutdown();          // kill the half-started process so it can't linger
                abortStart(event);
                return;
            }

            try {
                A2SQuery.A2SInfo info = A2SQuery.query(QUERY_HOST, QUERY_PORT, QUERY_TIMEOUT_MS);
                System.out.println("SUCCESSFUL FIRST POLL: " + info.serverName() + " / " + info.map());

                if (!setState(ServerState.STARTING, ServerState.ONLINE)) {
                    System.out.println("UNEXPECTED STATE: " + getState());
                }
                statusUpdate.sendOrEdit(event);
                globalState.release(GAME_KEY);
                cancel(readyTask);
                readyTask = null;
                monitor(event);

            } catch (SocketTimeoutException e) {
                System.out.println("QUERY PORT NOT READY YET");
            } catch (IOException e) {
                System.out.println("Query error: " + e.getMessage());
            }
        }, 15, 5, TimeUnit.SECONDS);

    }

    private void monitor(SlashCommandInteractionEvent event){
        empty_pings = 0;
        monitorTask = scheduler.scheduleWithFixedDelay(() -> {
            try {
                A2SQuery.A2SInfo info = A2SQuery.query(QUERY_HOST, QUERY_PORT, QUERY_TIMEOUT_MS);

                if (info.players() == 0) {
                    empty_pings++;
                    if (empty_pings > 1) {
                        empty_pings = 0;

                        // If this fails someone already moved us out of ONLINE
                        // (a manual /stop got there first) — leave it alone.
                        if (setState(ServerState.ONLINE, ServerState.STOPPING)) {
                            shutdown().thenRun(() -> statusUpdate.sendOrEdit(event));
                        }
                    }
                } else {
                    empty_pings = 0;
                }

            } catch (IOException e) {
                System.out.println("Monitor query failed: " + e.getMessage());
            }
        }, 35, 360, TimeUnit.SECONDS);
    }




    private static void cancel(ScheduledFuture<?> task){
        if (task != null) {
            task.cancel(false);
        }
    }

    /** Roll back to OFFLINE and hand the global lock back so other games aren't wedged. */
    private void abortStart(SlashCommandInteractionEvent event){
        setState(ServerState.STARTING, ServerState.OFFLINE);
        globalState.release(GAME_KEY);
        statusUpdate.sendOrEdit(event);
    }





}
