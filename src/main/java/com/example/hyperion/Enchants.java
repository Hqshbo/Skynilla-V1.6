package com.example.hyperion;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class Enchants {
    public static final ResourceKey<Enchantment> SMELTING_TOUCH = key("smelting_touch");
    public static final ResourceKey<Enchantment> LIFESTEAL = key("lifesteal");
    public static final ResourceKey<Enchantment> ENERGIZER = key("energizer");
    public static final ResourceKey<Enchantment> HARVESTING = key("harvesting");
    public static final ResourceKey<Enchantment> REPLENISH = key("replenish");

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, name));
    }

    public static int level(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        for (var entry : stack.getEnchantments().entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            if (holder.is(enchantment)) return entry.getIntValue();
        }
        return 0;
    }

    public static final ResourceKey<Enchantment> ENERGIZER_X = key("energizer_x");

    /** Starts an item's cooldown, unless Energizer-X or (where allowed) creative mode removes it. */
    public static void cooldown(Player player, ItemStack stack, int ticks, boolean freeInCreative) {
        if (noCooldown(player, stack, freeInCreative)) return;
        player.getCooldowns().addCooldown(stack, abilityTicks(stack, ticks));
    }

    public static boolean noCooldown(Player player, ItemStack stack, boolean freeInCreative) {
        return level(stack, ENERGIZER_X) > 0 || freeInCreative && player.isCreative();
    }

    /** Energizer shortens ability timers by 25%. */
    public static int abilityTicks(ItemStack stack, int ticks) {
        return level(stack, ENERGIZER) > 0 ? Math.round(ticks * 0.75f) : ticks;
    }
}
