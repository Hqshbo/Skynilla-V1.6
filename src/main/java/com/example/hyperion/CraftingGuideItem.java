package com.example.hyperion;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class CraftingGuideItem extends Item {
    public CraftingGuideItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new GuideMenu(id, inventory),
                    GuiArt.title("gui_guide")));
        }
        return InteractionResult.SUCCESS;
    }
}
