package com.example.hyperion;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Remembers which secret items a player has held, so the guide can reveal them. */
public final class Discoveries {
    private static final TagKey<Item> SECRET = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "guide_secret"));
    private static final AttachmentType<List<String>> FOUND = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "discoveries"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    public static boolean has(Player player, String id) {
        return player.getAttachedOrElse(FOUND, List.of()).contains(id);
    }

    public static void check(Player player, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(SECRET)) return;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (has(player, id)) return;
        List<String> found = new ArrayList<>(player.getAttachedOrElse(FOUND, List.of()));
        found.add(id);
        player.setAttached(FOUND, List.copyOf(found));
    }
}
