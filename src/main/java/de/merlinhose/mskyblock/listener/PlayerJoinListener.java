package de.merlinhose.mskyblock.listener;

import de.merlinhose.mskyblock.island.IslandManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

    private final IslandManager islandManager;

    public PlayerJoinListener(
            IslandManager islandManager
    ) {
        this.islandManager = islandManager;
    }

    @EventHandler
    public void onPlayerJoin(
            PlayerJoinEvent event
    ) {
        islandManager.updateOwnerName(
                event.getPlayer()
        );
    }
}