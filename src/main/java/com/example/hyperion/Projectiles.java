package com.example.hyperion;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Spawns arrows and fireballs, and removes spent ones so they can't be picked up. */
public final class Projectiles {
    private static final List<Entity> SPENT_CHECK = new ArrayList<>();

    public static Entity create(ServerLevel level, String vanillaName) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", vanillaName))
                .create(level, EntitySpawnReason.MOB_SUMMONED);
    }

    public static Projectile shoot(ServerLevel level, LivingEntity owner, String kind, Vec3 direction,
                                   float speed, float spread) {
        if (!(create(level, kind) instanceof Projectile projectile)) return null;
        projectile.setOwner(owner);
        projectile.setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
        projectile.shoot(direction.x, direction.y, direction.z, speed, spread);
        level.addFreshEntity(projectile);
        SPENT_CHECK.add(projectile);
        return projectile;
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> SPENT_CHECK.removeIf(entity -> {
            boolean spent = entity.tickCount > 100
                    || entity.tickCount > 1 && entity.getDeltaMovement().lengthSqr() < 0.01;
            if (spent) entity.discard();
            return spent || entity.isRemoved();
        }));
    }
}
