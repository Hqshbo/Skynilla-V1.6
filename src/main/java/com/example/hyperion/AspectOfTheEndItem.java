package com.example.hyperion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

public class AspectOfTheEndItem extends Item {
    private static final int MAX_CHARGES = 20;
    private static final int RECHARGE_TICKS = 200; // 10 seconds per charge
    private static final int COOLDOWN_TICKS = 1;   // 0.05 seconds

    // Charges belong to the player, so carrying two swords gives no extra charges
    private static final Map<UUID, Charges> CHARGES = new HashMap<>();

    private static final class Charges {
        int used;
        long nextRefill;
    }

    public AspectOfTheEndItem(Item.Properties properties) {
        super(properties);
    }

    private static Charges refill(ServerPlayer player, ServerLevel level, int rechargeTicks) {
        long now = level.getServer().overworld().getGameTime();
        Charges charges = CHARGES.computeIfAbsent(player.getUUID(), id -> new Charges());
        // A time far in the future means another world was loaded, so start full
        if (charges.nextRefill > now + RECHARGE_TICKS) charges.used = 0;
        // Picking up Energizer shortens a recharge that is already running
        charges.nextRefill = Math.min(charges.nextRefill, now + rechargeTicks);
        while (charges.used > 0 && now >= charges.nextRefill) {
            charges.used--;
            charges.nextRefill += rechargeTicks;
        }
        return charges;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        int rechargeTicks = Enchants.abilityTicks(stack, RECHARGE_TICKS);
        Charges charges = refill(user, server, rechargeTicks);
        if (Stuns.teleportBlocked(player)) {
            player.sendOverlayMessage(Component.literal("Something is holding you in place"));
            return InteractionResult.FAIL;
        }
        boolean infinite = Enchants.noCooldown(player, stack, true);
        if (!infinite && charges.used >= MAX_CHARGES) {
            player.sendOverlayMessage(Component.literal("No teleport charges left"));
            return InteractionResult.FAIL;
        }
        if (charges.used == 0) charges.nextRefill = server.getServer().overworld().getGameTime() + rechargeTicks;
        if (!infinite) charges.used++;

        Teleport.forward(server, player, 10.0);
        Enchants.cooldown(player, stack, COOLDOWN_TICKS, true);
        player.sendOverlayMessage(Component.literal("Charges: "
                + (infinite ? "infinite" : (MAX_CHARGES - charges.used) + "/" + MAX_CHARGES)));
        updateTooltip(user, stack);
        return InteractionResult.SUCCESS;
    }

    private static Component line(String text, ChatFormatting color) {
        return Component.literal(text).withStyle(style -> style.withColor(color).withItalic(false));
    }

    private static void updateTooltip(ServerPlayer player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel level)) return;
        int rechargeTicks = Enchants.abilityTicks(stack, RECHARGE_TICKS);
        Charges charges = refill(player, level, rechargeTicks);
        boolean infinite = Enchants.noCooldown(player, stack, true);
        ItemLore lore = new ItemLore(List.of(
                line(infinite ? "Charges: infinite" : "Charges: " + (MAX_CHARGES - charges.used) + "/" + MAX_CHARGES,
                        ChatFormatting.AQUA),
                line(infinite ? "No cooldown" : "Recharge: " + (rechargeTicks / 20.0) + "s per charge",
                        ChatFormatting.GRAY),
                Component.empty(),
                line("EPIC SWORD", ChatFormatting.DARK_PURPLE).copy().withStyle(ChatFormatting.BOLD)));
        if (!lore.equals(stack.get(DataComponents.LORE))) stack.set(DataComponents.LORE, lore);
    }

    /** Keeps the charge count in the tooltip up to date. */
    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    Discoveries.check(player, stack);
                    if (stack.is(ModItems.ASPECT_OF_THE_END)) updateTooltip(player, stack);
                    if (stack.is(ModItems.HYPERION)) HyperionItem.updateTooltip(stack);
                }
            }
        });
    }

    // Stops the sword dipping in your hand every time the tooltip changes
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand,
                                                  ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() != newStack.getItem();
    }
}
