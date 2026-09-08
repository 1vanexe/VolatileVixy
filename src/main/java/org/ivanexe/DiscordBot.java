package org.ivanexe;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.ivanexe.config.ConfigManager;
import org.ivanexe.listener.MyListener;

public class DiscordBot {
    // Global
    private static boolean isHosting = false;
    private static final Logger logger = LoggerFactory.getLogger(DiscordBot.class);
    private static JDA api;
    public static void main(String[] args) {

        String token = ConfigManager.vixy_token;

        if(token == null || token.isBlank()){
            logger.error("token is not in environment");
            return;
        }

        try {
            api = JDABuilder.createDefault(token)
                    .enableIntents(GatewayIntent.GUILD_MESSAGES,GatewayIntent.MESSAGE_CONTENT)
                    .addEventListeners(new MyListener())
                    .setActivity(Activity.customStatus("learning"))
                    .build();

            api.awaitReady();
            logger.info("Vixy is up and running!");
            api.updateCommands().queue();
            //registerSlashCommands();

        } catch(Exception e){
            logger.error("Error occured starting bot: ",e);
            return;
        }
    }

    // Setting up slash commands to autofill
    public static void registerSlashCommands(){

        if(api == null){
            logger.error("JDA uninitialized");
            return;
        }

        logger.info("Registering slash commands...");
        api.updateCommands()
                .addCommands(Commands.slash("start", "Starts server with current settings"))
                .addCommands(Commands.slash("stop", "Saves and stop server"))
                .addCommands(Commands.slash("status","View latest status and change settings"))
                .addCommands(Commands.slash("difficulty", "Change difficulty")
                        .addOption(OptionType.STRING, "level","standard, harder or soulslike", true))
                // Queue will send the new set of commands to discord,
                // This will override any existing global commands with the new set provided.
                .queue(
                        success -> logger.info("Commands registered successfully"),
                        failure -> logger.error("Failed to register commands", failure));

    }

    public static boolean isRunning(){
        return isHosting;
    }
    public static void setState(boolean x){
        isHosting = x;
    }


}
