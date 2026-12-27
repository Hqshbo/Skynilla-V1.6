package com.example.hyperion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** A chest screen used as buttons. Nothing in it can be taken out. */
public class SlayerMenu extends ChestMenu {
    private final Container icons;
    private SlayerType type;       // null on the front page
    private boolean lootPage;

    public SlayerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(54));
    }

    private SlayerMenu(int id, Inventory inventory, Container icons) {
        super(MenuType.GENERIC_9x6, id, inventory, icons, 6);
        this.icons = icons;
        draw(inventory.player);
    }

    /** A 3D boss head, drawn with its own item model. */
    private static ItemStack head(SlayerType slayer, String name, String... lines) {
        ItemStack stack = icon("minecraft:paper", name, ChatFormatting.GOLD, lines);
        stack.set(DataComponents.ITEM_MODEL,
                Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "head_" + slayer.entity));
        return stack;
    }

    private static ItemStack icon(String item, String name, ChatFormatting color, String... lines) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(name).withStyle(style -> style.withColor(color).withItalic(false)));
        List<Component> lore = new ArrayList<>();
        for (String line : lines) {
            lore.add(Component.literal(line)
                    .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)));
        }
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    private static final int[] HEAD_SLOTS = {11, 13, 15, 30, 32};
    private static final int[] TIER_SLOTS = {28, 30, 32, 34};
    private static final int BACK = 45;
    private static final int LOOT = 49;

    private void draw(Player player) {
        icons.clearContent();
        if (type == null) {
            for (SlayerType each : SlayerType.values()) {
                int xp = SlayerData.xp(player, each);
                icons.setItem(HEAD_SLOTS[each.ordinal()], head(each, each.bossName(), each.title + " Slayer",
                        "Level " + SlayerData.level(xp), SlayerData.progress(xp), "Click to open"));
            }
            if (Slayers.active(player.getUUID())) {
                icons.setItem(LOOT, icon("minecraft:barrier", "Cancel current quest", ChatFormatting.RED));
            }
            return;
        }
        icons.setItem(BACK, icon("minecraft:arrow", "Back", ChatFormatting.WHITE));
        int xp = SlayerData.xp(player, type);
        icons.setItem(13, head(type, type.bossName(), type.title + " Slayer level " + SlayerData.level(xp),
                SlayerData.progress(xp)));
        int beaten = SlayerData.beaten(player, type);
        for (int tier = 1; tier <= 4; tier++) {
            List<String> lines = new ArrayList<>();
            if (lootPage) {
                for (String entry : type.drops[tier - 1]) {
                    String[] parts = entry.split(":");
                    lines.add(parts[parts.length - 1] + "x " + parts[parts.length - 2].replace('_', ' '));
                }
                if (tier == 4) lines.add("1%: " + type.rareDrop.replace('_', ' '));
                if (type == SlayerType.SKELETON && tier >= 3) lines.add("3%: handle of precision");
                icons.setItem(TIER_SLOTS[tier - 1], icon("minecraft:chest", "Tier " + tier + " loot",
                        ChatFormatting.AQUA, lines.toArray(new String[0])));
                continue;
            }
            boolean open = tier <= beaten + 1;
            lines.add(type.hearts[tier - 1] + " hearts, " + type.damage[tier - 1] + " damage");
            for (String ability : type.abilities(tier)) lines.add("Ability: " + ability);
            lines.add("Reward: " + SlayerData.TIER_XP[tier - 1] + " slayer XP");
            lines.add(open ? "Click to start" : "Beat Tier " + (tier - 1) + " first");
            icons.setItem(TIER_SLOTS[tier - 1], icon(open ? "minecraft:lime_dye" : "minecraft:gray_dye",
                    "Tier " + tier, open ? ChatFormatting.GREEN : ChatFormatting.RED, lines.toArray(new String[0])));
        }
        if (!lootPage) icons.setItem(LOOT, icon("minecraft:chest", "Loot pool", ChatFormatting.AQUA));
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (player instanceof ServerPlayer server && slot >= 0 && slot < 54 && !icons.getItem(slot).isEmpty()) {
            if (type == null) {
                for (int k = 0; k < HEAD_SLOTS.length; k++) {
                    if (slot == HEAD_SLOTS[k]) type = SlayerType.values()[k];
                }
                if (slot == LOOT) Slayers.cancel(server);
            } else if (slot == BACK) {
                if (lootPage) lootPage = false;
                else type = null;
            } else if (!lootPage && slot == LOOT) {
                lootPage = true;
            } else if (!lootPage) {
                for (int tier = 1; tier <= 4; tier++) {
                    if (slot != TIER_SLOTS[tier - 1]) continue;
                    Slayers.start(server, type, tier);
                    if (Slayers.active(server.getUUID())) {
                        server.closeContainer();
                        return;
                    }
                }
            }
            draw(player);
        }
        // Undo anything the client predicted
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
