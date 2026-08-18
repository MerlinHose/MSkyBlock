package de.merlinhose.mskyblock.island;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public class IslandGrid {

    private final int spacing;
    private final int columns;
    private final int islandY;

    public IslandGrid(
            int spacing,
            int columns,
            int islandY
    ) {
        this.spacing = Math.max(64, spacing);
        this.columns = Math.max(1, columns);
        this.islandY = islandY;
    }

    public int findNextFreeSlot(
            Collection<Island> islands
    ) {
        Set<Integer> usedSlots = new HashSet<>();

        for (Island island : islands) {
            usedSlots.add(
                    island.getSlot()
            );
        }

        int slot = 0;

        while (usedSlots.contains(slot)) {
            slot++;
        }

        return slot;
    }

    public Location getCenter(
            World world,
            int slot
    ) {
        int column = slot % columns;
        int row = slot / columns;

        double x = (double) column * spacing;
        double z = (double) row * spacing;

        return new Location(
                world,
                x,
                islandY,
                z
        );
    }

    public Location getSpawn(
            World world,
            int slot
    ) {
        Location center = getCenter(
                world,
                slot
        );

        return new Location(
                world,
                center.getBlockX() + 0.5,
                center.getBlockY() + 1.0,
                center.getBlockZ() + 0.5,
                0.0F,
                0.0F
        );
    }

    public int getSpacing() {
        return spacing;
    }

    public int getColumns() {
        return columns;
    }

    public int getIslandY() {
        return islandY;
    }
}