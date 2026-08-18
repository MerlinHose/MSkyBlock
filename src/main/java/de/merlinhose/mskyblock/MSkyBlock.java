package de.merlinhose.mskyblock;

import de.merlinhose.mskyblock.command.IslandCommand;
import de.merlinhose.mskyblock.island.IslandGenerator;
import de.merlinhose.mskyblock.island.IslandGrid;
import de.merlinhose.mskyblock.island.IslandManager;
import de.merlinhose.mskyblock.listener.PlayerJoinListener;
import de.merlinhose.mskyblock.world.SkyBlockWorldManager;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class MSkyBlock extends JavaPlugin {

    private SkyBlockWorldManager worldManager;
    private IslandGrid islandGrid;
    private IslandGenerator islandGenerator;
    private IslandManager islandManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        int islandY =
                getConfig().getInt(
                        "grid.island-y",
                        100
                );

        int spacing =
                Math.max(
                        64,
                        getConfig().getInt(
                                "grid.spacing",
                                512
                        )
                );

        int columns =
                Math.max(
                        1,
                        getConfig().getInt(
                                "grid.columns",
                                100
                        )
                );

        int starterRadius =
                Math.max(
                        2,
                        getConfig().getInt(
                                "island.starter-radius",
                                4
                        )
                );

        int maximumDeleteRadius =
                Math.max(
                        starterRadius + 4,
                        spacing / 2 - 1
                );

        int deleteRadius =
                Math.min(
                        maximumDeleteRadius,
                        Math.max(
                                starterRadius + 4,
                                getConfig().getInt(
                                        "island.delete-radius",
                                        32
                                )
                        )
                );

        int deleteBlocksPerTick =
                Math.max(
                        1000,
                        getConfig().getInt(
                                "island.delete-blocks-per-tick",
                                12000
                        )
                );

        String worldName =
                getConfig().getString(
                        "world.name",
                        "mskyblock"
                );

        if (worldName == null
                || worldName.isBlank()) {
            throw new IllegalStateException(
                    "world.name darf nicht leer sein."
            );
        }

        worldManager =
                new SkyBlockWorldManager(
                        this,
                        worldName,
                        islandY + 1
                );

        World world =
                worldManager.loadOrCreateWorld();

        islandGrid =
                new IslandGrid(
                        spacing,
                        columns,
                        islandY
                );

        islandGenerator =
                new IslandGenerator(
                        this,
                        starterRadius,
                        deleteRadius,
                        deleteBlocksPerTick
                );

        islandManager =
                new IslandManager(
                        this,
                        worldManager,
                        islandGrid,
                        islandGenerator
                );

        islandManager.loadIslands();

        registerCommand();
        registerListeners();

        getLogger().info(
                "MSkyBlock aktiviert. "
                        + islandManager.getIslands().size()
                        + " Inseln geladen. Welt: "
                        + world.getName()
        );
    }

    private void registerCommand() {
        PluginCommand command =
                getCommand("island");

        if (command == null) {
            throw new IllegalStateException(
                    "Command 'island' fehlt in plugin.yml."
            );
        }

        IslandCommand executor =
                new IslandCommand(
                        this,
                        islandManager
                );

        command.setExecutor(
                executor
        );

        command.setTabCompleter(
                executor
        );
    }

    private void registerListeners() {
        getServer()
                .getPluginManager()
                .registerEvents(
                        new PlayerJoinListener(
                                islandManager
                        ),
                        this
                );
    }

    @Override
    public void onDisable() {
        if (islandGenerator != null) {
            islandGenerator.shutdown();
        }

        if (islandManager != null) {
            islandManager.saveIslands();
        }
    }

    public SkyBlockWorldManager getWorldManager() {
        return worldManager;
    }

    public IslandGrid getIslandGrid() {
        return islandGrid;
    }

    public IslandGenerator getIslandGenerator() {
        return islandGenerator;
    }

    public IslandManager getIslandManager() {
        return islandManager;
    }
}