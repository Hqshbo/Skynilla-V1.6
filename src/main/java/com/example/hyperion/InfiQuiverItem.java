package com.example.hyperion;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

public class InfiQuiverItem extends Item {
    public static final int SLOTS = 7;

    public InfiQuiverItem(Item.Properties properties) {
        super(properties);
    }

    public static NonNullList<ItemStack> contents(ItemStack quiver) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    /**
     * A free copy of the arrow in the first slot of a carried quiver, or an empty stack.
     * The copy is marked so the fired arrow can't be picked up and duplicated.
     */
    public static ItemStack freeArrow(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModItems.INFIQUIVER)) continue;
            ItemStack first = contents(stack).get(0);
            if (first.isEmpty() || !first.is(ItemTags.ARROWS)) continue;
            ItemStack copy = first.copyWithCount(1);
            copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
            return copy;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack quiver = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new QuiverMenu(id, inventory, quiver),
                    Component.literal("InfiQuiver")));
        }
        return InteractionResult.SUCCESS;
    }
}
