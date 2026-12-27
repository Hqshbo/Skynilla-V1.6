package com.example.hyperion;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An ender pearl that is never used up. */
public class EverpearlItem extends Item {
    private static final int COOLDOWN_TICKS = 100; // 5 seconds

    public EverpearlItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            if (Stuns.teleportBlocked(player)) {
                player.sendOverlayMessage(Component.literal("Something is holding you in place"));
                return InteractionResult.FAIL;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (Projectiles.create(server, "ender_pearl") instanceof Projectile pearl) {
                Vec3 look = player.getLookAngle();
                pearl.setOwner(player);
                pearl.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
                pearl.shoot(look.x, look.y, look.z, 1.5f, 1.0f);
                server.addFreshEntity(pearl);
                server.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5f, 1.5f);
                Enchants.cooldown(player, stack, COOLDOWN_TICKS, false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
