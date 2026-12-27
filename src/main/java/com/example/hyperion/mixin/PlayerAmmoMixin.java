package com.example.hyperion.mixin;

import com.example.hyperion.InfiQuiverItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerAmmoMixin {
    // Bows and crossbows take their ammunition from the InfiQuiver first
    @Inject(method = "getProjectile", at = @At("HEAD"), cancellable = true)
    private void hyperion$quiverArrow(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (!(weapon.getItem() instanceof ProjectileWeaponItem)) return;
        ItemStack arrow = InfiQuiverItem.freeArrow((Player) (Object) this);
        if (!arrow.isEmpty()) cir.setReturnValue(arrow);
    }
}
