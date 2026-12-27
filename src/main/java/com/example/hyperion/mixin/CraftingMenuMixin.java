package com.example.hyperion.mixin;

import com.example.hyperion.Enchanted;
import com.example.hyperion.ModItems;
import com.example.hyperion.SlayerData;
import com.example.hyperion.SlayerType;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {
    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void hyperion$stackedResult(Container container, CallbackInfo ci) {
        if (!(container instanceof CraftingContainer grid)) return;
        CraftingMenu menu = (CraftingMenu) (Object) this;
        // Slot 10 is the first player inventory slot
        if (!(menu.getSlot(10).container instanceof Inventory inventory)) return;
        if (!(inventory.player instanceof ServerPlayer player)) return;
        Enchanted.Match recipe = Enchanted.match(grid);
        if (recipe == null) return;
        if (recipe.output() == ModItems.ROTTEN_WAND
                && SlayerData.level(SlayerData.xp(player, SlayerType.ZOMBIE)) < 4) {
            return;
        }

        ItemStack result = recipe.result(player.level().registryAccess());
        menu.getSlot(0).set(result);
        // The game has just told the client the slot is empty, so send the real result after that
        menu.setRemoteSlot(0, result);
        player.connection.send(new ClientboundContainerSetSlotPacket(
                menu.containerId, menu.incrementStateId(), 0, result));
    }
}
