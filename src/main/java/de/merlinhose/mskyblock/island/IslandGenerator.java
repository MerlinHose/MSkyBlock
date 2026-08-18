package de.merlinhose.mskyblock.island;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class IslandGenerator {

    private final JavaPlugin plugin;
    private final int starterRadius;
    private final int deleteRadius;
    private final int deleteBlocksPerTick;
    private final Set<BukkitRunnable> deletionTasks;

    public IslandGenerator(
            JavaPlugin plugin,
            int starterRadius,
            int deleteRadius,
            int deleteBlocksPerTick
    ) {
        this.plugin = plugin;
        this.starterRadius = Math.max(
                2,
                starterRadius
        );
        this.deleteRadius = Math.max(
                starterRadius + 4,
                deleteRadius
        );
        this.deleteBlocksPerTick = Math.max(
                1000,
                deleteBlocksPerTick
        );
        this.deletionTasks =
                new HashSet<>();
    }

    public void generateIsland(
            Island island
    ) {
        Location center =
                island.getCenter();

        World world =
                center.getWorld();

        if (world == null) {
            throw new IllegalStateException(
                    "Island-Welt ist nicht verfügbar."
            );
        }

        int centerX =
                center.getBlockX();

        int centerY =
                center.getBlockY();

        int centerZ =
                center.getBlockZ();

        for (int x = -starterRadius;
             x <= starterRadius;
             x++) {
            for (int z = -starterRadius;
                 z <= starterRadius;
                 z++) {
                double distance =
                        Math.sqrt(
                                x * x + z * z
                        );

                if (distance
                        > starterRadius + 0.25) {
                    continue;
                }

                int thickness =
                        Math.max(
                                1,
                                (int) Math.round(
                                        (starterRadius - distance)
                                                * 0.8
                                ) + 1
                        );

                for (int depth = 0;
                     depth < thickness;
                     depth++) {
                    Material material;

                    if (depth == 0) {
                        material =
                                Material.GRASS_BLOCK;
                    } else if (depth <= 2) {
                        material =
                                Material.DIRT;
                    } else {
                        material =
                                Material.STONE;
                    }

                    world.getBlockAt(
                            centerX + x,
                            centerY - depth,
                            centerZ + z
                    ).setType(
                            material,
                            false
                    );
                }
            }
        }

        generateTree(
                world,
                centerX - 2,
                centerY + 1,
                centerZ - 2
        );

        generateChest(
                world,
                centerX + 2,
                centerY + 1,
                centerZ + 2
        );
    }

    private void generateTree(
            World world,
            int x,
            int y,
            int z
    ) {
        for (int height = 0;
             height < 4;
             height++) {
            world.getBlockAt(
                    x,
                    y + height,
                    z
            ).setType(
                    Material.OAK_LOG,
                    false
            );
        }

        for (int layer = 2;
             layer <= 4;
             layer++) {
            int radius =
                    layer == 4
                            ? 1
                            : 2;

            for (int offsetX = -radius;
                 offsetX <= radius;
                 offsetX++) {
                for (int offsetZ = -radius;
                     offsetZ <= radius;
                     offsetZ++) {
                    if (layer == 4
                            && Math.abs(offsetX) == 1
                            && Math.abs(offsetZ) == 1) {
                        continue;
                    }

                    int blockY =
                            y + layer;

                    Block block =
                            world.getBlockAt(
                                    x + offsetX,
                                    blockY,
                                    z + offsetZ
                            );

                    if (block.getType().isAir()) {
                        block.setType(
                                Material.OAK_LEAVES,
                                false
                        );
                    }
                }
            }
        }

        world.getBlockAt(
                x,
                y + 4,
                z
        ).setType(
                Material.OAK_LEAVES,
                false
        );
    }

    private void generateChest(
            World world,
            int x,
            int y,
            int z
    ) {
        Block block =
                world.getBlockAt(
                        x,
                        y,
                        z
                );

        block.setType(
                Material.CHEST,
                false
        );

        if (!(block.getState()
                instanceof Chest chest)) {
            return;
        }

        chest.getBlockInventory().setItem(
                0,
                new ItemStack(
                        Material.WATER_BUCKET
                )
        );

        chest.getBlockInventory().setItem(
                1,
                new ItemStack(
                        Material.LAVA_BUCKET
                )
        );

        chest.getBlockInventory().setItem(
                2,
                new ItemStack(
                        Material.OAK_SAPLING,
                        2
                )
        );

        chest.getBlockInventory().setItem(
                3,
                new ItemStack(
                        Material.BONE_MEAL,
                        8
                )
        );
    }

    public boolean deleteIsland(
            Island island,
            Runnable completion
    ) {
        Location center =
                island.getCenter();

        World world =
                center.getWorld();

        if (world == null) {
            return false;
        }

        removeEntities(
                world,
                center
        );

        int centerX =
                center.getBlockX();

        int centerZ =
                center.getBlockZ();

        int minY =
                world.getMinHeight();

        int maxY =
                world.getMaxHeight();

        BukkitRunnable task =
                new BukkitRunnable() {

                    private int offsetX =
                            -deleteRadius;

                    private int offsetZ =
                            -deleteRadius;

                    private int y =
                            minY;

                    @Override
                    public void run() {
                        int processed = 0;

                        while (processed
                                < deleteBlocksPerTick) {
                            if (offsetX
                                    > deleteRadius) {
                                deletionTasks.remove(
                                        this
                                );

                                cancel();

                                completion.run();

                                return;
                            }

                            Block block =
                                    world.getBlockAt(
                                            centerX
                                                    + offsetX,
                                            y,
                                            centerZ
                                                    + offsetZ
                                    );

                            if (!block.getType()
                                    .isAir()) {
                                block.setType(
                                        Material.AIR,
                                        false
                                );
                            }

                            processed++;
                            y++;

                            if (y >= maxY) {
                                y = minY;
                                offsetZ++;

                                if (offsetZ
                                        > deleteRadius) {
                                    offsetZ =
                                            -deleteRadius;

                                    offsetX++;
                                }
                            }
                        }
                    }
                };

        deletionTasks.add(task);

        task.runTaskTimer(
                plugin,
                1L,
                1L
        );

        return true;
    }

    private void removeEntities(
            World world,
            Location center
    ) {
        double verticalRadius =
                world.getMaxHeight()
                        - world.getMinHeight();

        List<Entity> entities =
                world.getNearbyEntities(
                                center,
                                deleteRadius,
                                verticalRadius,
                                deleteRadius
                        )
                        .stream()
                        .toList();

        for (Entity entity : entities) {
            if (entity
                    instanceof Player) {
                continue;
            }

            entity.remove();
        }
    }

    public int getDeleteRadius() {
        return deleteRadius;
    }

    public void shutdown() {
        for (BukkitRunnable task
                : List.copyOf(
                deletionTasks
        )) {
            task.cancel();
        }

        deletionTasks.clear();
    }
}