package org.ivanexe.responses;

import org.ivanexe.config.ConfigManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class ResponsePicker {
    private static Map<String, List<String>> startPhrases;
    private static Map<String, List<String>> stopPhrases;

    public static void readVixyRes(){
        try{
            List<String> palStartPhrases = Files.readAllLines(Path.of(ConfigManager.RESPONSES_PATH + "vixyres.txt"));
            //int palStartPhraseCount = palStartPhrases.size();

            List<String> palStopPhrases = Files.readAllLines(Path.of(ConfigManager.RESPONSES_PATH +"stopres.txt"));
            //int palStopPhraseCount = palStopPhrases.size();

            List<String> valStartPhrases = Files.readAllLines(Path.of(ConfigManager.RESPONSES_PATH + "valres.txt"));
            List<String> valStopRes = Files.readAllLines(Path.of(ConfigManager.RESPONSES_PATH + "valstopres.txt"));


            startPhrases = Map.of("palworld", palStartPhrases, "valheim",valStartPhrases);
            stopPhrases = Map.of("palworld", palStopPhrases, "valheim", valStopRes);
        }catch(Exception e){
            throw new RuntimeException(e);
        }
    }

    public static String getStartPhrase(String game){
        List<String> rep = startPhrases.get(game);
        return rep.get(ThreadLocalRandom.current().nextInt(0,rep.size()));
    }

    public static String getStopPhrase(String game){
        List<String> rep = stopPhrases.get(game);
        return rep.get(ThreadLocalRandom.current().nextInt(0,rep.size()));
    }




}
