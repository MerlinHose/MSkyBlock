package de.merlinhose.mskyblock.island;

import de.merlinhose.mskyblock.world.SkyBlockWorldManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class IslandManager {

    private final JavaPlugin plugin;
    private final SkyBlockWorldManager worldManager;
    private final IslandGrid islandGrid;
    private final IslandGenerator islandGenerator;
    private final IslandStorage islandStorage;

    private final Map<UUID, Island> islandsById;
    private final Map<UUID, Island> islandsByOwner;
    private final Set<UUID> deletingOwners;

    public IslandManager(
            JavaPlugin plugin,
            SkyBlockWorldManager worldManager,
            IslandGrid islandGrid,
            IslandGenerator islandGenerator
    ) {
        this.plugin = plugin;
        this.worldManager = worldManager;
        this.islandGrid = islandGrid;
        this.islandGenerator = islandGenerator;
        this.islandStorage =
                new IslandStorage(plugin);
        this.islandsById =
                new HashMap<>();
        this.islandsByOwner =
                new HashMap<>();
        this.deletingOwners =
                new HashSet<>();
    }

    public void loadIslands() {
        islandsById.clear();
        islandsByOwner.clear();

        Map<UUID, Island> loaded =
                islandStorage.loadIslands(
                        worldManager.getWorld()
                );

        for (Island island
                : loaded.values()) {
            islandsById.put(
                    island.getId(),
                    island
            );

            islandsByOwner.put(
                    island.getOwner(),
                    island
            );
        }
    }

    public void saveIslands() {
        islandStorage.saveIslands(
                islandsById.values()
        );
    }

    public Island createIsland(
            Player player
    ) {
        UUID owner =
                player.getUniqueId();

        if (islandsByOwner.containsKey(owner)
                || deletingOwners.contains(owner)) {
            return null;
        }

        int slot =
                islandGrid.findNextFreeSlot(
                        islandsById.values()
                );

        World world =
                worldManager.getWorld();

        Location center =
                islandGrid.getCenter(
                        world,
                        slot
                );

        Location spawn =
                islandGrid.getSpawn(
                        world,
                        slot
                );

        Island island =
                new Island(
                        UUID.randomUUID(),
                        owner,
                        player.getName(),
                        slot,
                        center,
                        spawn,
                        System.currentTimeMillis()
                );

        try {
            islandGenerator.generateIsland(
                    island
            );
        } catch (RuntimeException exception) {
            plugin.getLogger().severe(
                    "Insel für "
                            + player.getName()
                            + " konnte nicht erstellt werden: "
                            + exception.getMessage()
            );

            return null;
        }

        islandsById.put(
                island.getId(),
                island
        );

        islandsByOwner.put(
                owner,
                island
        );

        saveIslands();

        return island;
    }

    public CompletableFuture<Boolean> teleportToIsland(
            Player player,
            Island island
    ) {
        if (isDeleting(
                island.getOwner()
        )) {
            return CompletableFuture.completedFuture(
                    false
            );
        }

        return player.teleportAsync(
                island.getSpawn()
        );
    }

    public boolean deleteIsland(
            Player owner,
            Consumer<Boolean> completion
    ) {
        UUID ownerId =
                owner.getUniqueId();

        Island island =
                islandsByOwner.get(
                        ownerId
                );

        if (island == null
                || deletingOwners.contains(
                ownerId
        )) {
            return false;
        }

        Location fallback =
                getFallbackLocation();

        if (fallback == null) {
            completion.accept(false);
            return false;
        }

        deletingOwners.add(
                ownerId
        );

        if (!teleportPlayersAway(
                island,
                fallback
        )) {
            deletingOwners.remove(
                    ownerId
            );

            completion.accept(false);
            return false;
        }

        boolean started =
                islandGenerator.deleteIsland(
                        island,
                        () -> {
                            islandsById.remove(
                                    island.getId()
                            );

                            islandsByOwner.remove(
                                    island.getOwner()
                            );

                            deletingOwners.remove(
                                    island.getOwner()
                            );

                            saveIslands();

                            completion.accept(true);
                        }
                );

        if (!started) {
            deletingOwners.remove(
                    ownerId
            );

            completion.accept(false);

            return false;
        }

        return true;
    }

    private boolean teleportPlayersAway(
            Island island,
            Location fallback
    ) {
        World islandWorld =
                island.getCenter()
                        .getWorld();

        if (islandWorld == null) {
            return false;
        }

        Location center =
                island.getCenter();

        int radius =
                islandGenerator.getDeleteRadius();

        for (Player player
                : islandWorld.getPlayers()) {
            Location location =
                    player.getLocation();

            if (Math.abs(
                    location.getX()
                            - center.getX()
            ) > radius) {
                continue;
            }

            if (Math.abs(
                    location.getZ()
                            - center.getZ()
            ) > radius) {
                continue;
            }

            if (!player.teleport(
                    fallback
            )) {
                return false;
            }
        }

        return true;
    }

    private Location getFallbackLocation() {
        World skyBlockWorld =
                worldManager.getWorld();

        String configuredWorld =
                plugin.getConfig().getString(
                        "world.fallback-world",
                        "world"
                );

        if (configuredWorld != null) {
            World fallbackWorld =
                    Bukkit.getWorld(
                            configuredWorld
                    );

            if (fallbackWorld != null
                    && !fallbackWorld.equals(
                    skyBlockWorld
            )) {
                return fallbackWorld
                        .getSpawnLocation();
            }
        }

        for (World world
                : Bukkit.getWorlds()) {
            if (!world.equals(
                    skyBlockWorld
            )) {
                return world
                        .getSpawnLocation();
            }
        }

        return null;
    }

    public Island getIslandByOwner(
            UUID owner
    ) {
        return islandsByOwner.get(
                owner
        );
    }

    public Island getIslandByOwnerName(
            String ownerName
    ) {
        if (ownerName == null) {
            return null;
        }

        return islandsByOwner.values()
                .stream()
                .filter(
                        island -> island
                                .getOwnerName()
                                .equalsIgnoreCase(
                                        ownerName
                                )
                )
                .findFirst()
                .orElse(null);
    }

    public boolean hasIsland(
            UUID owner
    ) {
        return islandsByOwner.containsKey(
                owner
        );
    }

    public boolean isDeleting(
            UUID owner
    ) {
        return deletingOwners.contains(
                owner
        );
    }

    public Collection<Island> getIslands() {
        return List.copyOf(
                islandsById.values()
        );
    }

    public List<String> getOwnerNames() {
        return islandsByOwner.values()
                .stream()
                .filter(
                        island -> !isDeleting(
                                island.getOwner()
                        )
                )
                .map(
                        Island::getOwnerName
                )
                .distinct()
                .sorted(
                        String.CASE_INSENSITIVE_ORDER
                )
                .toList();
    }

    public void updateOwnerName(
            Player player
    ) {
        Island island =
                getIslandByOwner(
                        player.getUniqueId()
                );

        if (island == null) {
            return;
        }

        if (island.getOwnerName()
                .equals(
                        player.getName()
                )) {
            return;
        }

        island.setOwnerName(
                player.getName()
        );

        saveIslands();
    }

    public Island getIslandById(
            UUID id
    ) {
        return islandsById.get(id);
    }
}