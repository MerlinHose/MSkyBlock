package de.merlinhose.mskyblock.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public final class MessageFormatter {

    private static final MiniMessage MINI_MESSAGE =
            MiniMessage.miniMessage();

    private MessageFormatter() {
    }

    public static Component parse(
            String text
    ) {
        return MINI_MESSAGE.deserialize(
                text == null
                        ? ""
                        : text
        );
    }
}