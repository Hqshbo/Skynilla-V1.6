package com.example.hyperion;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Teleport {
    /** Moves forward in small steps and stops before the first solid obstacle. */
    public static void forward(ServerLevel level, Player player, double distance) {
        Vec3 look = player.getLookAngle();
        Vec3 offset = Vec3.ZERO;
        for (double d = 0.25; d <= distance; d += 0.25) {
            Vec3 next = look.scale(d);
            if (!level.noCollision(player, player.getBoundingBox().move(next))) break;
            offset = next;
        }
        player.stopRiding();
        player.teleportTo(player.getX() + offset.x, player.getY() + offset.y, player.getZ() + offset.z);
        // Drop the speed built up while falling, on the server and the player's own screen
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        if (player instanceof ServerPlayer user) user.connection.send(new ClientboundSetEntityMotionPacket(user));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
