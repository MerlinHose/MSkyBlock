package de.merlinhose.mskyblock.command;

import de.merlinhose.mskyblock.island.Island;
import de.merlinhose.mskyblock.island.IslandManager;
import de.merlinhose.mskyblock.util.MessageFormatter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class IslandCommand implements TabExecutor {

    private final JavaPlugin plugin;
    private final IslandManager islandManager;
    private final Map<UUID, Long> deleteConfirmations;

    public IslandCommand(
            JavaPlugin plugin,
            IslandManager islandManager
    ) {
        this.plugin = plugin;
        this.islandManager = islandManager;
        this.deleteConfirmations =
                new HashMap<>();
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(
                    MessageFormatter.parse(
                            "<red>Dieser Command kann nur von Spielern benutzt werden."
                    )
            );
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Benutzung: /island <create|visit|delete>"
                    )
            );
            return true;
        }

        return switch (
                args[0].toLowerCase(
                        Locale.ROOT
                )
                ) {
            case "create" ->
                    handleCreate(
                            player,
                            args
                    );

            case "visit" ->
                    handleVisit(
                            player,
                            args
                    );

            case "delete" ->
                    handleDelete(
                            player,
                            args
                    );

            default -> {
                player.sendMessage(
                        MessageFormatter.parse(
                                "<red>Benutzung: /island <create|visit|delete>"
                        )
                );

                yield true;
            }
        };
    }

    private boolean handleCreate(
            Player player,
            String[] args
    ) {
        if (!player.hasPermission(
                "mskyblock.island.create"
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Dafür hast du keine Berechtigung."
                    )
            );
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Benutzung: /island create"
                    )
            );
            return true;
        }

        if (islandManager.hasIsland(
                player.getUniqueId()
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Du besitzt bereits eine Insel."
                    )
            );
            return true;
        }

        if (islandManager.isDeleting(
                player.getUniqueId()
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Deine alte Insel wird momentan gelöscht."
                    )
            );
            return true;
        }

        Island island =
                islandManager.createIsland(
                        player
                );

        if (island == null) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Deine Insel konnte nicht erstellt werden."
                    )
            );
            return true;
        }

        player.sendMessage(
                MessageFormatter.parse(
                        "<green>Deine Insel wurde erstellt."
                )
        );

        islandManager.teleportToIsland(
                player,
                island
        ).thenAccept(
                success -> {
                    if (!success
                            && player.isOnline()) {
                        player.sendMessage(
                                MessageFormatter.parse(
                                        "<red>Die Teleportation zu deiner Insel ist fehlgeschlagen."
                                )
                        );
                    }
                }
        );

        return true;
    }

    private boolean handleVisit(
            Player player,
            String[] args
    ) {
        if (!player.hasPermission(
                "mskyblock.island.visit"
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Dafür hast du keine Berechtigung."
                    )
            );
            return true;
        }

        if (args.length != 2) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Benutzung: /island visit <player>"
                    )
            );
            return true;
        }

        Island island =
                islandManager
                        .getIslandByOwnerName(
                                args[1]
                        );

        if (island == null) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Dieser Spieler besitzt keine Insel."
                    )
            );
            return true;
        }

        if (islandManager.isDeleting(
                island.getOwner()
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Diese Insel wird momentan gelöscht."
                    )
            );
            return true;
        }

        islandManager.teleportToIsland(
                player,
                island
        ).thenAccept(
                success -> {
                    if (!player.isOnline()) {
                        return;
                    }

                    if (!success) {
                        player.sendMessage(
                                MessageFormatter.parse(
                                        "<red>Die Teleportation ist fehlgeschlagen."
                                )
                        );
                        return;
                    }

                    player.sendMessage(
                            MessageFormatter.parse(
                                    "<green>Du besuchst jetzt die Insel von <yellow>"
                                            + island.getOwnerName()
                                            + "<green>."
                            )
                    );
                }
        );

        return true;
    }

    private boolean handleDelete(
            Player player,
            String[] args
    ) {
        if (!player.hasPermission(
                "mskyblock.island.delete"
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Dafür hast du keine Berechtigung."
                    )
            );
            return true;
        }

        if (!islandManager.hasIsland(
                player.getUniqueId()
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Du besitzt keine Insel."
                    )
            );
            return true;
        }

        if (islandManager.isDeleting(
                player.getUniqueId()
        )) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Deine Insel wird bereits gelöscht."
                    )
            );
            return true;
        }

        if (args.length == 1) {
            createDeleteConfirmation(
                    player
            );

            return true;
        }

        if (args.length == 2
                && args[1].equalsIgnoreCase(
                "confirm"
        )) {
            return confirmDelete(
                    player
            );
        }

        player.sendMessage(
                MessageFormatter.parse(
                        "<red>Benutzung: /island delete [confirm]"
                )
        );

        return true;
    }

    private void createDeleteConfirmation(
            Player player
    ) {
        long seconds =
                Math.max(
                        5L,
                        plugin.getConfig().getLong(
                                "island.delete-confirm-seconds",
                                30L
                        )
                );

        long expiresAt =
                System.currentTimeMillis()
                        + seconds * 1000L;

        UUID playerId =
                player.getUniqueId();

        deleteConfirmations.put(
                playerId,
                expiresAt
        );

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> deleteConfirmations.remove(
                        playerId,
                        expiresAt
                ),
                seconds * 20L
        );

        player.sendMessage(
                MessageFormatter.parse(
                        "<red><bold>Achtung!</bold> <red>Deine Insel wird vollständig gelöscht."
                )
        );

        player.sendMessage(
                MessageFormatter.parse(
                        "<yellow>Bestätige innerhalb von "
                                + seconds
                                + " Sekunden mit <gold>/island delete confirm<yellow>."
                )
        );
    }

    private boolean confirmDelete(
            Player player
    ) {
        UUID playerId =
                player.getUniqueId();

        Long expiresAt =
                deleteConfirmations.remove(
                        playerId
                );

        if (expiresAt == null
                || expiresAt
                < System.currentTimeMillis()) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Du musst die Löschung zuerst mit <yellow>/island delete <red>starten."
                    )
            );
            return true;
        }

        boolean started =
                islandManager.deleteIsland(
                        player,
                        success -> {
                            if (!player.isOnline()) {
                                return;
                            }

                            if (success) {
                                player.sendMessage(
                                        MessageFormatter.parse(
                                                "<green>Deine Insel wurde vollständig gelöscht."
                                        )
                                );
                            } else {
                                player.sendMessage(
                                        MessageFormatter.parse(
                                                "<red>Deine Insel konnte nicht gelöscht werden."
                                        )
                                );
                            }
                        }
                );

        if (!started) {
            player.sendMessage(
                    MessageFormatter.parse(
                            "<red>Die Löschung konnte nicht gestartet werden."
                    )
            );
            return true;
        }

        player.sendMessage(
                MessageFormatter.parse(
                        "<yellow>Deine Insel wird jetzt gelöscht."
                )
        );

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player)) {
            return List.of();
        }

        if (args.length == 1) {
            return filter(
                    List.of(
                            "create",
                            "visit",
                            "delete"
                    ),
                    args[0]
            );
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase(
                "visit"
        )) {
            return filter(
                    islandManager.getOwnerNames(),
                    args[1]
            );
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase(
                "delete"
        )) {
            return filter(
                    List.of("confirm"),
                    args[1]
            );
        }

        return List.of();
    }

    private List<String> filter(
            List<String> values,
            String input
    ) {
        String lowerInput =
                input.toLowerCase(
                        Locale.ROOT
                );

        return values.stream()
                .filter(
                        value -> value
                                .toLowerCase(
                                        Locale.ROOT
                                )
                                .startsWith(
                                        lowerInput
                                )
                )
                .toList();
    }
}