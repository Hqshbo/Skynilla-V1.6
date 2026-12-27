package com.example.hyperion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RenderBowItem extends BowItem {
    private static final float VOLLEY_SPEED = 2.0f;    // about 4 damage per arrow
    private static final float CHARGED_SPEED = 3.0f;   // about 6 damage on the first hit
    private static final float BOUNCE_DAMAGE = 8.0f;
    private static final float VULNERABLE_MULTIPLIER = 1.15f;
    private static final int STUN_TICKS = 35;          // 1.75 seconds
    private static final int VULNERABLE_TICKS = 100;   // 5 seconds

    private static final int BOUNCE_TICKS = 10;        // 0.5 seconds in the air
    private static final int VOLLEY_COOLDOWN = 4;      // 0.2 seconds
    private static final double BOUNCE_HEIGHT = 3.0;

    /** What an arrow carries from the bow and the ammunition. */
    private record Shot(boolean volley, float power, int punch, ItemStack ammo) {}

    private static final Map<Entity, Shot> SHOTS = new HashMap<>();
    private static final Map<UUID, Long> LAST_VOLLEY = new HashMap<>();
    private static final Map<LivingEntity, Long> VULNERABLE = new HashMap<>();
    private static final List<Bounce> BOUNCES = new ArrayList<>();

    private static final class Bounce {
        final LivingEntity target;
        final ServerPlayer shooter;
        final float power;
        Entity arrow;
        Vec3 from;
        int age;
        int hits;

        Bounce(LivingEntity target, ServerPlayer shooter, float power) {
            this.target = target;
            this.shooter = shooter;
            this.power = power;
        }
    }

    public RenderBowItem(Properties properties) {
        super(properties);
    }

    /** The arrow to fire, using one up if it has to. Empty if the player has none. */
    private static ItemStack useArrow(ServerPlayer player, ItemStack bow) {
        ItemStack free = InfiQuiverItem.freeArrow(player);
        if (!free.isEmpty()) return free;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ItemTags.ARROWS)) continue;
            ItemStack used = stack.copyWithCount(1);
            boolean infinite = stack.is(Items.ARROW) && Enchants.level(bow, Enchantments.INFINITY) > 0;
            if (!player.isCreative() && !infinite) stack.shrink(1);
            return used;
        }
        return player.isCreative() ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    private static Projectile fire(ServerLevel level, ServerPlayer player, ItemStack bow, ItemStack ammo,
                                   Vec3 direction, float speed, boolean volley) {
        Projectile arrow = Projectiles.shoot(level, player,
                ammo.is(Items.SPECTRAL_ARROW) ? "spectral_arrow" : "arrow", direction, speed, 0.0f);
        if (arrow == null) return null;
        int power = Enchants.level(bow, Enchantments.POWER);
        float multiplier = power == 0 ? 1.0f : 1.0f + 0.25f * (power + 1); // same scaling as a bow
        if (Enchants.level(bow, Enchantments.FLAME) > 0) arrow.igniteForSeconds(100);
        SHOTS.put(arrow, new Shot(volley, multiplier, Enchants.level(bow, Enchantments.PUNCH), ammo));
        return arrow;
    }

    /** Left click: three arrows, at most once per tick (0.05 seconds). */
    public static void volley(ServerPlayer player) {
        if (!player.getMainHandItem().is(ModItems.RENDER) || player.isSpectator()) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        Long last = LAST_VOLLEY.get(player.getUUID());
        ItemStack bow = player.getMainHandItem();
        // At most once per tick even with no cooldown
        int wait = 1;
        if (!Enchants.noCooldown(player, bow, true)) wait = Enchants.abilityTicks(bow, VOLLEY_COOLDOWN);
        if (last != null && now - last < wait) return;
        ItemStack ammo = useArrow(player, bow);
        if (ammo.isEmpty()) return;
        LAST_VOLLEY.put(player.getUUID(), now);

        Vec3 look = player.getLookAngle();
        for (int angle = -6; angle <= 6; angle += 6) {
            fire(level, player, bow, ammo, look.yRot((float) Math.toRadians(angle)), VOLLEY_SPEED, true);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    /** Right click, held and released: the bouncing shot. */
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        float power = getPowerForTime(getUseDuration(stack, entity) - remainingTime);
        if (power < 0.9f || !(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
            return false;
        }
        ItemStack ammo = useArrow(player, stack);
        if (ammo.isEmpty()) return false;
        fire(server, player, stack, ammo, player.getLookAngle(), CHARGED_SPEED, false);
        server.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.5f, 1.8f);
        return true;
    }

    public static float onDamage(LivingEntity victim, DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        Shot shot = direct == null ? null : SHOTS.remove(direct);
        if (shot != null) {
            amount *= shot.power();
            if (shot.volley()) victim.invulnerableTime = 0; // so all three arrows can land
            if (shot.punch() > 0) {
                Vec3 push = direct.getDeltaMovement().multiply(1, 0, 1).normalize().scale(0.6 * shot.punch());
                victim.push(push.x, 0.1, push.z);
            }
            // Tipped arrows last an eighth as long as their potion, like vanilla
            for (MobEffectInstance effect : shot.ammo()
                    .getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
                victim.addEffect(new MobEffectInstance(effect.getEffect(),
                        Math.max(1, effect.getDuration() / 8), effect.getAmplifier()));
            }
            if (!shot.volley() && source.getEntity() instanceof ServerPlayer player) {
                BOUNCES.add(new Bounce(victim, player, shot.power()));
            }
        }
        Long until = VULNERABLE.get(victim);
        if (until != null && victim.level().getGameTime() < until) {
            return amount * VULNERABLE_MULTIPLIER;
        }
        return amount;
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SHOTS.keySet().removeIf(Entity::isRemoved);
            VULNERABLE.entrySet().removeIf(entry -> entry.getKey().isRemoved()
                    || entry.getKey().level().getGameTime() >= entry.getValue());
            BOUNCES.removeIf(RenderBowItem::tickBounce);
        });
    }

    /** Flies high for 1.5 seconds, then homes back onto the target. Twice. True when finished. */
    private static boolean tickBounce(Bounce bounce) {
        LivingEntity target = bounce.target;
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || bounce.shooter.isRemoved()) {
            if (bounce.arrow != null) bounce.arrow.discard();
            return true;
        }
        Vec3 top = new Vec3(target.getX(), target.getY() + target.getBbHeight(), target.getZ());
        if (bounce.arrow == null) {
            bounce.arrow = Projectiles.create(level, "arrow");
            if (bounce.arrow == null) return true;
            bounce.arrow.noPhysics = true; // only for show: damage is dealt below
            bounce.arrow.setNoGravity(true);
            bounce.arrow.setPos(top.x, top.y, top.z);
            bounce.from = top;
            level.addFreshEntity(bounce.arrow);
        }
        bounce.age++;
        double progress = bounce.age / (double) BOUNCE_TICKS;
        // Slide from where it left towards where the target is now, along a high arc
        Vec3 spot = bounce.from.lerp(top, progress * progress)
                .add(0, Math.sin(Math.PI * progress) * BOUNCE_HEIGHT, 0);
        Vec3 step = spot.subtract(bounce.arrow.position());
        bounce.arrow.setDeltaMovement(step); // points the arrow the way it is going
        bounce.arrow.setPos(spot.x, spot.y, spot.z);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y, spot.z, 2, 0.05, 0.05, 0.05, 0);

        if (bounce.age < BOUNCE_TICKS) return false;
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().indirectMagic(bounce.shooter, bounce.shooter),
                BOUNCE_DAMAGE * bounce.power);
        if (++bounce.hits == 1) {
            Stuns.stun(target, STUN_TICKS);
            bounce.age = 0;
            bounce.from = top;
            return false;
        }
        VULNERABLE.put(target, level.getGameTime() + VULNERABLE_TICKS);
        bounce.arrow.discard();
        return true;
    }
}
