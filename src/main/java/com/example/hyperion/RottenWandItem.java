package com.example.hyperion;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Leaves an 8x8 cloud that slows and hurts mobs for 5 seconds, and heals the caster. */
public class RottenWandItem extends Item {
    private static final Identifier SLOW = Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "rotten_odor");
    private static final List<Cloud> CLOUDS = new ArrayList<>();
    private static final List<LivingEntity> SLOWED = new ArrayList<>();

    private static final class Cloud {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 centre;
        int age;

        Cloud(ServerLevel level, ServerPlayer owner, Vec3 centre) {
            this.level = level;
            this.owner = owner;
            this.centre = centre;
        }
    }

    public RottenWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
            ItemStack stack = player.getItemInHand(hand);
            CLOUDS.add(new Cloud(server, user, player.pick(10.0, 0.0f, false).getLocation()));
            Enchants.cooldown(player, stack, 100, false);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ZOMBIE_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.5f);
        }
        return InteractionResult.SUCCESS;
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (LivingEntity entity : SLOWED) {
                AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.removeModifier(SLOW);
            }
            SLOWED.clear();
            CLOUDS.removeIf(RottenWandItem::tick);
        });
    }

    private static boolean tick(Cloud cloud) {
        cloud.age++;
        Vec3 c = cloud.centre;
        if (cloud.age % 3 == 0) {
            cloud.level.sendParticles(ParticleTypes.SNEEZE, c.x, c.y + 0.6, c.z, 30, 2.1, 0.5, 2.1, 0.01);
        }
        AABB area = new AABB(c.x - 4, c.y - 1, c.z - 4, c.x + 4, c.y + 2.5, c.z + 4);
        for (LivingEntity target : cloud.level.getEntitiesOfClass(LivingEntity.class, area,
                e -> HyperionItem.isTarget(cloud.owner, e))) {
            AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW, -0.2,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                SLOWED.add(target);
            }
            if (cloud.age % 20 == 0) {
                if (target.hurtServer(cloud.level,
                        cloud.level.damageSources().indirectMagic(cloud.owner, cloud.owner), 0.5f)) {
                    cloud.owner.heal(0.25f);
                }
            }
        }
        return cloud.age >= 100;
    }
}
