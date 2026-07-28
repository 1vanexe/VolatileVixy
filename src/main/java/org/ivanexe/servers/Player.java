package org.ivanexe.servers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Player {
    public String name;
    public String accountName;
    public String playerId;
    public String userId;
    public String ip;
    public int ping;

}
