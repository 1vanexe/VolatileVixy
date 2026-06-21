package org.ivanexe.servers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.ivanexe.states.ServerState;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.Map;

public class PalServer implements IServer{
    private final ObjectMapper jsonRequest = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();

    @Override
    public void start() {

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
