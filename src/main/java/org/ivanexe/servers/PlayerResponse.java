package org.ivanexe.servers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerResponse(List<Player> players) {
}
