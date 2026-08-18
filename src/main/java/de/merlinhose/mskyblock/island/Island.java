package de.merlinhose.mskyblock.island;

import org.bukkit.Location;

import java.util.UUID;

public class Island {

    private final UUID id;
    private final UUID owner;
    private final int slot;
    private final Location center;
    private final Location spawn;
    private final long createdAt;

    private String ownerName;

    public Island(
            UUID id,
            UUID owner,
            String ownerName,
            int slot,
            Location center,
            Location spawn,
            long createdAt
    ) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.slot = slot;
        this.center = center.clone();
        this.spawn = spawn.clone();
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public int getSlot() {
        return slot;
    }

    public Location getCenter() {
        return center.clone();
    }

    public Location getSpawn() {
        return spawn.clone();
    }

    public long getCreatedAt() {
        return createdAt;
    }
}