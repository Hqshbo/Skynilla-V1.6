package com.example.hyperion;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** Menu backgrounds are a single large character in a custom font, used as the menu's title. */
public final class GuiArt {
    public static Component title(String font) {
        FontDescription description = new FontDescription.Resource(
                Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, font));
        // First character steps left to the menu's edge, second draws the picture
        return Component.literal("\uF801\uF000")
                .withStyle(style -> style.withFont(description).withColor(0xFFFFFF));
    }
}
