package com.example.hyperion;

import com.example.hyperion.mixin.DisplayInvoker;
import com.example.hyperion.mixin.TextDisplayInvoker;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;

/** Floating name and red health bar that rides on top of a slayer boss. */
public final class BossBar {
    private static final int STEPS = 50; // one bar picture per 2% of health

    public static Entity create(ServerLevel level, Mob boss, SlayerType type, int tier) {
        Entity display = Projectiles.create(level, "text_display");
        if (display == null) return null;
        display.setPos(boss.getX(), boss.getY() + boss.getBbHeight(), boss.getZ());
        ((DisplayInvoker) display).hyperion$setBillboard(Display.BillboardConstraints.CENTER);
        update(display, boss, type, tier, 0);
        level.addFreshEntity(display);
        display.startRiding(boss);
        return display;
    }

    public static void update(Entity display, Mob boss, SlayerType type, int tier, int hits) {
        int step = (int) Math.ceil(STEPS * boss.getHealth() / boss.getMaxHealth());
        step = Math.max(0, Math.min(STEPS, step));
        int frame = (int) (boss.level().getGameTime() / 3 % 4); // the names shimmer
        String label = type.bossName().toUpperCase(java.util.Locale.ROOT) + " " + "I II III IV".split(" ")[tier - 1];
        Component text = styled("* " + label + " *", "boss_" + type.entity + "_" + frame).append("\n")
                ;
        // The hit shield takes the health bar's place until it breaks
        text = ((net.minecraft.network.chat.MutableComponent) text).append(hits > 0
                ? Component.literal("HITS " + hits + "/" + BossAI.HIT_SHIELD[tier - 1]).withStyle(style -> style.withColor(0xD070FF).withBold(true))
                : styled(String.valueOf((char) (0xE000 + step)), "boss_bar"));
        // Blank lines underneath lift the text clear of the model's head
        ((TextDisplayInvoker) display).hyperion$setText(
                ((net.minecraft.network.chat.MutableComponent) text).append("\n \n "));
    }

    private static net.minecraft.network.chat.MutableComponent styled(String text, String font) {
        FontDescription description = new FontDescription.Resource(
                Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, font));
        return Component.literal(text).withStyle(style -> style.withFont(description).withColor(0xFFFFFF));
    }
}
