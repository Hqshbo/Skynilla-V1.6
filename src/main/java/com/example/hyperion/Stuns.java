package com.example.hyperion;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Holds stunned creatures still, and remembers who is blocked from teleporting. */
public final class Stuns {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "stunned");
    private static final Map<LivingEntity, Integer> STUNNED = new HashMap<>();
    /** Players held by a slayer boss. Refilled every tick by the slayer code. */
    public static final Set<UUID> HELD = new HashSet<>();

    public static void stun(LivingEntity target, int ticks) {
        STUNNED.merge(target, ticks, Math::max);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 9));
        AttributeInstance jump = target.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.addOrUpdateTransientModifier(new AttributeModifier(ID, -1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static boolean isStunned(LivingEntity entity) {
        return STUNNED.containsKey(entity);
    }

    public static boolean teleportBlocked(Player player) {
        return HELD.contains(player.getUUID()) || STUNNED.containsKey(player);
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> STUNNED.entrySet().removeIf(entry -> {
            LivingEntity target = entry.getKey();
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
            }
            entry.setValue(entry.getValue() - 1);
            boolean over = entry.getValue() <= 0 || target.isRemoved() || !target.isAlive();
            if (over) {
                AttributeInstance jump = target.getAttribute(Attributes.JUMP_STRENGTH);
                if (jump != null) jump.removeModifier(ID);
            }
            return over;
        }));
    }
}
