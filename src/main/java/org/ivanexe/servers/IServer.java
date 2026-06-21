package org.ivanexe.servers;
import java.util.concurrent.CompletableFuture;

public interface IServer {

    void start();
    CompletableFuture<Void> shutdown();
    void save();

}
