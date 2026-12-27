package com.example.hyperion;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/** Saved per player: XP for each slayer, then the highest tier beaten for each. */
public final class SlayerData {
    private static final int TYPES = SlayerType.values().length;
    private static final int[] LEVELS = {10, 80, 300, 600, 1200, 2500};
    public static final int[] TIER_XP = {5, 10, 20, 45};

    private static final AttachmentType<List<Integer>> DATA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "slayer_progress"),
            builder -> builder.persistent(Codec.INT.listOf()).copyOnDeath());

    public static void initialize() {
        // Loading this class registers the saved data
    }

    private static List<Integer> read(Player player) {
        List<Integer> values = new ArrayList<>(player.getAttachedOrElse(DATA, List.of()));
        while (values.size() < TYPES * 2) values.add(0);
        return values;
    }

    public static int xp(Player player, SlayerType type) {
        return read(player).get(type.ordinal());
    }

    public static int beaten(Player player, SlayerType type) {
        return read(player).get(TYPES + type.ordinal());
    }

    public static int level(int xp) {
        int level = 0;
        while (level < LEVELS.length && xp >= LEVELS[level]) level++;
        return level;
    }

    public static String progress(int xp) {
        int level = level(xp);
        return level == LEVELS.length ? xp + " XP (max level)" : xp + "/" + LEVELS[level] + " XP to level " + (level + 1);
    }

    public static void recordKill(Player player, SlayerType type, int tier) {
        List<Integer> values = read(player);
        values.set(type.ordinal(), values.get(type.ordinal()) + TIER_XP[tier - 1]);
        values.set(TYPES + type.ordinal(), Math.max(values.get(TYPES + type.ordinal()), tier));
        player.setAttached(DATA, List.copyOf(values));
    }
}
