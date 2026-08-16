package org.ivanexe.responses;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ResponsePicker {
    private static List<String> startPhrases;
    private static int startPhraseCount;
    private static List<String> stopPhrases;
    private static int stopPhraseCount;

    public static void readVixyRes(){
        try{
            startPhrases = Files.readAllLines(Path.of("/home/steam/vixy/src/main/vixyres.txt"));
            startPhraseCount = startPhrases.size();

            stopPhrases = Files.readAllLines(Path.of("/home/steam/vixy/src/main/stopres.txt"));
            stopPhraseCount = stopPhrases.size();
        }catch(Exception e){
            throw new RuntimeException(e);
        }
    }

    public static String getStartPhrase(){
        return startPhrases.get(ThreadLocalRandom.current().nextInt(0,startPhraseCount));
    }

    public static String getStopPhrase(){
        return stopPhrases.get(ThreadLocalRandom.current().nextInt(0,stopPhraseCount));
    }




}
