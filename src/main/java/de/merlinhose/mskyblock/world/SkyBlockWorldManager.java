package de.merlinhose.mskyblock.world;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.java.JavaPlugin;

public class SkyBlockWorldManager {

    private final JavaPlugin plugin;
    private final String worldName;
    private final int spawnY;

    private World world;

    public SkyBlockWorldManager(
            JavaPlugin plugin,
            String worldName,
            int spawnY
    ) {
        this.plugin = plugin;
        this.worldName = worldName;
        this.spawnY = spawnY;
    }

    public World loadOrCreateWorld() {
        World existingWorld = Bukkit.getWorld(worldName);

        if (existingWorld != null) {
            world = existingWorld;
            return world;
        }

        WorldCreator creator = new WorldCreator(worldName)
                .environment(World.Environment.NORMAL)
                .generator(
                        new VoidChunkGenerator(spawnY)
                )
                .generateStructures(false);

        world = creator.createWorld();

        if (world == null) {
            throw new IllegalStateException(
                    "SkyBlock-Welt '"
                            + worldName
                            + "' konnte nicht erstellt werden."
            );
        }

        plugin.getLogger().info(
                "SkyBlock-Welt '"
                        + worldName
                        + "' wurde geladen."
        );

        return world;
    }

    public World getWorld() {
        if (world == null) {
            throw new IllegalStateException(
                    "SkyBlock-Welt wurde noch nicht geladen."
            );
        }

        return world;
    }

    public String getWorldName() {
        return worldName;
    }
}