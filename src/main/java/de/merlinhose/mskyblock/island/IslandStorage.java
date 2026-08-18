package de.merlinhose.mskyblock.island;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class IslandStorage {

    private final JavaPlugin plugin;
    private final File file;

    public IslandStorage(JavaPlugin plugin) {
        this.plugin = plugin;

        if (!plugin.getDataFolder().exists()
                && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning(
                    "Plugin-Ordner konnte nicht erstellt werden."
            );
        }

        this.file = new File(
                plugin.getDataFolder(),
                "islands.yml"
        );
    }

    public Map<UUID, Island> loadIslands(
            World world
    ) {
        Map<UUID, Island> islands =
                new HashMap<>();

        Set<UUID> usedOwners =
                new HashSet<>();

        Set<Integer> usedSlots =
                new HashSet<>();

        if (!file.exists()) {
            return islands;
        }

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(
                        file
                );

        ConfigurationSection section =
                config.getConfigurationSection(
                        "islands"
                );

        if (section == null) {
            return islands;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID islandId =
                        UUID.fromString(key);

                String path =
                        "islands." + key;

                String ownerString =
                        config.getString(
                                path + ".owner"
                        );

                if (ownerString == null) {
                    plugin.getLogger().warning(
                            "Insel '"
                                    + key
                                    + "' besitzt keinen Owner."
                    );
                    continue;
                }

                UUID owner =
                        UUID.fromString(
                                ownerString
                        );

                if (usedOwners.contains(owner)) {
                    plugin.getLogger().warning(
                            "Owner '"
                                    + owner
                                    + "' besitzt mehrere Inseln. Insel '"
                                    + key
                                    + "' wurde übersprungen."
                    );
                    continue;
                }

                String ownerName =
                        config.getString(
                                path + ".owner-name",
                                owner.toString()
                        );

                int slot =
                        config.getInt(
                                path + ".slot",
                                -1
                        );

                if (slot < 0) {
                    plugin.getLogger().warning(
                            "Insel '"
                                    + key
                                    + "' besitzt einen ungültigen Slot."
                    );
                    continue;
                }

                if (usedSlots.contains(slot)) {
                    plugin.getLogger().warning(
                            "Insel-Slot "
                                    + slot
                                    + " ist mehrfach vergeben. Insel '"
                                    + key
                                    + "' wurde übersprungen."
                    );
                    continue;
                }

                String storedWorld =
                        config.getString(
                                path + ".world"
                        );

                if (storedWorld == null
                        || !storedWorld.equals(
                        world.getName()
                )) {
                    plugin.getLogger().warning(
                            "Insel '"
                                    + key
                                    + "' gehört nicht zur aktuellen SkyBlock-Welt."
                    );
                    continue;
                }

                Location center =
                        loadLocation(
                                config,
                                path + ".center",
                                world
                        );

                Location spawn =
                        loadLocation(
                                config,
                                path + ".spawn",
                                world
                        );

                if (center == null
                        || spawn == null) {
                    plugin.getLogger().warning(
                            "Insel '"
                                    + key
                                    + "' besitzt ungültige Positionsdaten."
                    );
                    continue;
                }

                long createdAt =
                        config.getLong(
                                path + ".created-at",
                                System.currentTimeMillis()
                        );

                Island island =
                        new Island(
                                islandId,
                                owner,
                                ownerName,
                                slot,
                                center,
                                spawn,
                                createdAt
                        );

                islands.put(
                        islandId,
                        island
                );

                usedOwners.add(owner);
                usedSlots.add(slot);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning(
                        "Ungültige Insel-Daten bei '"
                                + key
                                + "'."
                );
            }
        }

        return islands;
    }

    private Location loadLocation(
            YamlConfiguration config,
            String path,
            World world
    ) {
        if (!config.contains(path + ".x")
                || !config.contains(path + ".y")
                || !config.contains(path + ".z")) {
            return null;
        }

        double x =
                config.getDouble(
                        path + ".x"
                );

        double y =
                config.getDouble(
                        path + ".y"
                );

        double z =
                config.getDouble(
                        path + ".z"
                );

        if (!Double.isFinite(x)
                || !Double.isFinite(y)
                || !Double.isFinite(z)) {
            return null;
        }

        float yaw =
                (float) config.getDouble(
                        path + ".yaw",
                        0.0
                );

        float pitch =
                (float) config.getDouble(
                        path + ".pitch",
                        0.0
                );

        if (!Float.isFinite(yaw)) {
            yaw = 0.0F;
        }

        if (!Float.isFinite(pitch)) {
            pitch = 0.0F;
        }

        return new Location(
                world,
                x,
                y,
                z,
                yaw,
                pitch
        );
    }

    public void saveIslands(
            Iterable<Island> islands
    ) {
        YamlConfiguration config =
                new YamlConfiguration();

        for (Island island : islands) {
            String path =
                    "islands."
                            + island.getId();

            Location center =
                    island.getCenter();

            Location spawn =
                    island.getSpawn();

            World world =
                    center.getWorld();

            if (world == null) {
                plugin.getLogger().warning(
                        "Insel '"
                                + island.getId()
                                + "' konnte nicht gespeichert werden."
                );
                continue;
            }

            config.set(
                    path + ".owner",
                    island.getOwner().toString()
            );

            config.set(
                    path + ".owner-name",
                    island.getOwnerName()
            );

            config.set(
                    path + ".slot",
                    island.getSlot()
            );

            config.set(
                    path + ".world",
                    world.getName()
            );

            config.set(
                    path + ".created-at",
                    island.getCreatedAt()
            );

            saveLocation(
                    config,
                    path + ".center",
                    center
            );

            saveLocation(
                    config,
                    path + ".spawn",
                    spawn
            );
        }

        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe(
                    "islands.yml konnte nicht gespeichert werden."
            );

            plugin.getLogger().severe(
                    exception.getMessage()
            );
        }
    }

    private void saveLocation(
            YamlConfiguration config,
            String path,
            Location location
    ) {
        config.set(
                path + ".x",
                location.getX()
        );

        config.set(
                path + ".y",
                location.getY()
        );

        config.set(
                path + ".z",
                location.getZ()
        );

        config.set(
                path + ".yaw",
                location.getYaw()
        );

        config.set(
                path + ".pitch",
                location.getPitch()
        );
    }
}