package org.ivanexe.commands;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import org.ivanexe.servers.IServer;
import org.ivanexe.states.ServerState;
import org.ivanexe.responses.ResponsePicker;

import static org.ivanexe.DiscordBot.isRunning;
import java.awt.Color;
import java.io.File;
import java.util.Map;

public class Status implements ICommand{

    private final File fp = new File("/home/steam/thumb/pal.jpg");
    private final File vp = new File("/home/steam/thumb/val.jpg");
    private final File pvp = new File("/home/steam/thumb/combined-image.jpg");
    FileUpload thumbnail = FileUpload.fromData(fp,"thumbnail.jpg");
    //FileUpload vailnail = FileUpload.fromData(vp,"val.jpg");
    //FileUpload palval = FileUpload.fromData(pvp, "palval.jpg");



    private String lastStatusUpdate = null;
    private Map<String, IServer> servers;


    @Override
    public String getName() {
        return "status";
    }

    @Override
    public String getDescription() {
        return "View latest status and change setting";
    }

    @Override
    public void execSlash(SlashCommandInteractionEvent event) {

        MessageEmbed messageEmbed = buildStatusEmbed();


        if(lastStatusUpdate != null) {
            event.getChannel().deleteMessageById(lastStatusUpdate).queue();
        }

        event.replyFiles(thumbnail)
                .addEmbeds(messageEmbed)
                .queue(hook -> {
                    // Since slash commands return hooks you must ask api
                    // for the actual message object which holds the real message id!!
                    hook.retrieveOriginal().queue(message -> {
                        lastStatusUpdate = message.getId();
                    });
                });



    }
    public void setServers(Map<String, IServer> s){
        this.servers = s;
    }

    public void setLastStatusUpdate(String id){
        this.lastStatusUpdate = id;
    }

    public boolean lastStatusExists(){
        return lastStatusUpdate != null;
    }

    public MessageEmbed buildStatusEmbed(){
        EmbedBuilder embedBuilder = new EmbedBuilder();

        int[] online = new int[2];
        if(servers.get("palworld").getState() == ServerState.ONLINE){
            online[0] = 1;
        }
        if(servers.get("valheim").getState() == ServerState.ONLINE){
            online[1] = 1;
        }


        if(fp.exists() && vp.exists() && pvp.exists()){
            embedBuilder.setThumbnail("attachment://thumbnail.jpg");
            thumbnail = FileUpload.fromData(fp, "thumbnail.jpg");
        }


        if(online[0] == 1){
            embedBuilder.setColor(Color.GREEN);
            embedBuilder.setDescription("#  \uD83D\uDFE2 Hosting");
            embedBuilder.addField("Join:","`104.13.242.178:8212`",false);
            if(online[1] == 1){
                embedBuilder.addField("Join valheim:", "`104.13.242.178:2456`",false);
                thumbnail = FileUpload.fromData(pvp, "thumbnail.jpg");
            }
        }else if(online[1] == 1){
            thumbnail = FileUpload.fromData(vp, "thumbnail.jpg");
            embedBuilder.setColor(Color.GREEN);
            embedBuilder.setDescription("#  \uD83D\uDFE2 Hosting");
            embedBuilder.addField("Join valheim:", "`104.13.242.178:2456`",false);

        }else{
            embedBuilder.setColor(Color.MAGENTA);
            embedBuilder.setDescription("# Ready");
            embedBuilder.addField("Join me","`***.***.***:****`",false);

        }
        embedBuilder.addField("Difficulty",ServerState.getDifficulty(),true);
        embedBuilder.addField("Scaling", "3x", true);
        embedBuilder.addField("Ram", ServerState.getMemFree(), true);


        return embedBuilder.build();
    }

    public MessageEmbed buildStatusEmbed(String message){
        EmbedBuilder embedBuilder = new EmbedBuilder();

        embedBuilder.setColor(Color.YELLOW);
        embedBuilder.setDescription(message);

        return embedBuilder.build();

    }

    public MessageEmbed buildAutoStopEmbed(String game){
        EmbedBuilder embedBuilder = new EmbedBuilder();

        embedBuilder.setColor(Color.MAGENTA);
        embedBuilder.setTitle("GracefulExit");
        embedBuilder.setDescription(ResponsePicker.getStopPhrase(game));

        return embedBuilder.build();
    }

    public void clearStatus(MessageChannelUnion channel){
        if(lastStatusUpdate != null){
            channel.deleteMessageById(lastStatusUpdate).queue();
            lastStatusUpdate = null;
        }
    }

    public void sendOrEdit(SlashCommandInteractionEvent event, String game){

        MessageEmbed messageEmbed = buildStatusEmbed();
        MessageChannel channel = event.getChannel();

        if(lastStatusUpdate == null){
            channel.sendMessageEmbeds(messageEmbed)
                    .addFiles(thumbnail)
                    .queue(
                    message-> lastStatusUpdate = message.getId()
            );
        } else {
            // Edit previous message
            channel.sendMessageEmbeds(buildAutoStopEmbed(game)).queue();
            MessageEditBuilder edit = new MessageEditBuilder();
            edit.setEmbeds(messageEmbed);
            edit.setFiles(thumbnail);

            channel.editMessageById(lastStatusUpdate, edit.build())
                    .queue(
                    success -> {}, failure -> {
                            lastStatusUpdate = null;
                            event.getChannel().sendMessageEmbeds(messageEmbed)
                                    .addFiles(thumbnail)
                                    .queue(
                                    message -> lastStatusUpdate = message.getId());

                    }
            );
        }


    }


}
