package com.example.hyperion.mixin;

import com.example.hyperion.Enchants;
import com.example.hyperion.ModItems;
import com.example.hyperion.Scrolls;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Shadow @Final private DataSlot cost;

    // RETURN catches every exit of the vanilla method, including early ones
    @Inject(method = "createResult", at = @At("RETURN"))
    private void hyperion$applyScroll(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack sword = menu.getSlot(0).getItem();
        ItemStack scroll = menu.getSlot(1).getItem();
        if (scroll.is(ModItems.ENERGIZER_X_BOOK)) {
            // Slot 3 is the first player inventory slot
            if (sword.is(ModItems.ABILITY_WEAPONS) && Enchants.level(sword, Enchants.ENERGIZER_X) == 0
                    && menu.getSlot(3).container instanceof Inventory inventory) {
                ItemStack upgraded = sword.copy();
                upgraded.enchant(inventory.player.level().registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchants.ENERGIZER_X), 1);
                menu.getSlot(2).set(upgraded);
                cost.set(30);
                menu.broadcastChanges();
            }
            return;
        }
        if (!Scrolls.canApply(sword, scroll)) return;

        menu.getSlot(2).set(Scrolls.apply(sword, scroll));
        cost.set(50);
        menu.broadcastChanges();
    }
}
