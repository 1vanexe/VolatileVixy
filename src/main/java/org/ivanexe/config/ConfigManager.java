package org.ivanexe.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//import java.util.Properties;

public class ConfigManager {

    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    //private static final Properties prop = new Properties();
    //private static final String fp = "config.properties";
    public static final String vixy_token;
    public static final String PAL_SERVER_PATH;
    public static final String VAL_SERVER_PATH;
    public static final String PAL_API_USER;
    public static final String PAL_API_PASS;
    public static final String RESPONSES_PATH;
    public static final String STEAM_CMD;

    static{
        vixy_token = getEnv("vixyToken");
        PAL_SERVER_PATH = getEnv("PAL_SERVER_PATH");
        VAL_SERVER_PATH = getEnv("VAL_SERVER_PATH");
        PAL_API_USER = getEnv("PAL_API_USER");
        PAL_API_PASS = getEnv("PAL_API_PASS");
        RESPONSES_PATH = getEnv("RESPONSES_PATH");
        STEAM_CMD = getEnv("STEAM_CMD");
    }

    private static String getEnv(String key){
        String token = System.getenv(key);

        if(token == null || token.isBlank()){
            logger.error(key + " .env cannot be found");
        }

        return token;

    }
}
