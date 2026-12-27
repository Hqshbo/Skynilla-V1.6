package com.example.hyperion;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** One row: seven arrow slots and two blocked ones. Saved into the quiver after every click. */
public class QuiverMenu extends ChestMenu {
    private final Container arrows;
    private final ItemStack quiver;

    public QuiverMenu(int id, Inventory inventory, ItemStack quiver) {
        this(id, inventory, quiver, new SimpleContainer(9));
    }

    private QuiverMenu(int id, Inventory inventory, ItemStack quiver, Container arrows) {
        super(MenuType.GENERIC_9x1, id, inventory, arrows, 1);
        this.arrows = arrows;
        this.quiver = quiver;
        var saved = InfiQuiverItem.contents(quiver);
        for (int slot = 0; slot < InfiQuiverItem.SLOTS; slot++) arrows.setItem(slot, saved.get(slot));
        for (int slot = InfiQuiverItem.SLOTS; slot < 9; slot++) {
            ItemStack blocked = new ItemStack(Items.BARRIER);
            blocked.set(DataComponents.CUSTOM_NAME, Component.literal("Closed slot"));
            arrows.setItem(slot, blocked);
        }
    }

    private void save() {
        java.util.List<ItemStack> items = new java.util.ArrayList<>();
        for (int slot = 0; slot < InfiQuiverItem.SLOTS; slot++) items.add(arrows.getItem(slot).copy());
        quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    private boolean allowed(int slot, int button, ContainerInput input, Player player) {
        if (slot >= InfiQuiverItem.SLOTS && slot < 9) return false;
        // The open quiver itself must not move
        if (slot >= 0 && slot < slots.size() && getSlot(slot).getItem() == quiver) return false;
        ItemStack incoming = getCarried();
        if (input.name().equals("SWAP")) {
            incoming = player.getInventory().getItem(button);
            if (incoming == quiver) return false;
        }
        boolean intoQuiver = slot >= 0 && slot < InfiQuiverItem.SLOTS;
        return !intoQuiver || incoming.isEmpty() || incoming.is(ItemTags.ARROWS);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (allowed(slot, button, input, player)) {
            super.clicked(slot, button, input, player);
            save();
        }
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = getSlot(index).getItem();
        if (stack.isEmpty() || stack == quiver) return ItemStack.EMPTY;
        if (index < InfiQuiverItem.SLOTS) {
            moveItemStackTo(stack, 9, slots.size(), true);
        } else if (index >= 9 && stack.is(ItemTags.ARROWS)) {
            moveItemStackTo(stack, 0, InfiQuiverItem.SLOTS, false);
        }
        getSlot(index).setChanged();
        save();
        return ItemStack.EMPTY;
    }
}
