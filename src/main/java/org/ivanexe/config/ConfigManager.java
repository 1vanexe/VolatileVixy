package org.ivanexe.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//import java.util.Properties;

public class ConfigManager {

    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    //private static final Properties prop = new Properties();
    //private static final String fp = "config.properties";

    public static String getToken(){
        String token = System.getenv("vixyToken");

        if(token == null || token.isBlank()){
            logger.error("Vixy token cannot be found");
        }

        return token;

    }
}
