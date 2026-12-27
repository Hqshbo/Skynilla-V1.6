package com.example.hyperion;

import com.example.hyperion.mixin.MobAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Every boss's movement, attacks and abilities. Times are in ticks, 20 to a second. */
public final class BossAI {
    // Zombie: speed as a multiple of a normal zombie, and ticks between hits (vanilla is 20)
    private static final double[] ZOMBIE_SPEED = {1.45, 1.45, 1.45, 1.45};
    private static final int[] ZOMBIE_SWING = {13, 11, 11, 10};
    private static final double[] SPIDER_SPEED = {1.10, 1.15, 1.20, 1.22};
    private static final double[] SKELETON_SPEED = {1.0, 1.0, 1.0, 1.0};
    private static final double[] BLAZE_SPEED = {1.10, 1.15, 1.20, 1.22};
    static final int[] HIT_SHIELD = {5, 7, 10, 12};
    private static final Identifier BOOST = Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "lunge_boost");
    private static final float[] SOUL_SQUEEZE = {0, 0.15f, 0.2f, 0.25f};
    private static final float[] DODGE = {0.2f, 0.2f, 0.2f, 0.2f};
    private static final int SKELETON_SHOT = 4;
    private static final int BLAZE_CYCLE = 28;
    private static final int ABILITY_EVERY = 240;  // 12 seconds
    private static final int MAX_MINIONS = 8;

    static final class State {
        int age;
        int shot;
        int swing;
        int strafe = 1;
        int dodgeWait;
        int abilityWait = ABILITY_EVERY;
        int casting;               // ticks left in the current ability
        int lunge;                 // ticks left in which a lunge can connect
        boolean nextLunge;
        int invincible;
        boolean enraged;
        boolean arisen;
        int hits;
        boolean secondShield;
        int outbursts;
        int demonlords;
        int maelstromLock;
        Mob miniboss;
        Vec3 lastSpot;
        BossModel model;
        int lungeWait = 70;
        int webWait = 100;
        int boost;
        Vec3 lungeStep;
        int blinkWait;
        int glyphWait = 40;
        int glyphHold;
        int glyphFlight;
        int glyphFuse;
        BlockPos glyph;
        Vec3 glyphFrom;
        Entity beacon;
        final List<Mob> minions = new ArrayList<>();
        final List<Timed> webs = new ArrayList<>();
        final List<Timed> fires = new ArrayList<>();
        final List<Entity> fireballs = new ArrayList<>();
        final List<Returning> returning = new ArrayList<>();
    }

    private static final class Timed {
        final BlockPos pos;
        int left;

        Timed(BlockPos pos, int left) {
            this.pos = pos;
            this.left = left;
        }
    }

    private static final class Returning {
        int left = 6;
    }

    static void setUp(Slayers.Quest quest) {
        Mob boss = quest.boss;
        int tier = quest.tier;
        State state = quest.ai;

        float health = quest.type.hearts[tier - 1] * 2;
        set(boss, Attributes.MAX_HEALTH, health);
        boss.setHealth(health);
        set(boss, Attributes.SCALE, 1.5);
        set(boss, Attributes.KNOCKBACK_RESISTANCE, 1.0);
        set(boss, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
        set(boss, Attributes.STEP_HEIGHT, 1.0);

        AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double base = speed.getBaseValue();
            switch (quest.type) {
                case ZOMBIE -> speed.setBaseValue(base * ZOMBIE_SPEED[tier - 1]);
                case SPIDER -> speed.setBaseValue(base * SPIDER_SPEED[tier - 1]);
                case SKELETON -> speed.setBaseValue(base * SKELETON_SPEED[tier - 1]);
                case BLAZE -> speed.setBaseValue(base * BLAZE_SPEED[tier - 1]);
                case ENDERMAN -> speed.setBaseValue(0.1725);
            }
        }
        // Equip first: picking up a bow gives a skeleton its goals back
        if (quest.type == SlayerType.SKELETON) {
            boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        }
        // Every boss is driven from here
        ((MobAccessor) boss).hyperion$goals().removeAllGoals(goal -> true);
        if (quest.type == SlayerType.ENDERMAN) {
            boss.setSilent(true);
            state.hits = HIT_SHIELD[tier - 1];
        }
    }

    private static void set(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> type,
                            double value) {
        AttributeInstance attribute = mob.getAttribute(type);
        if (attribute != null) attribute.setBaseValue(value);
    }

    /** Removes everything a boss summoned or placed. */
    static void cleanUp(Slayers.Quest quest) {
        State state = quest.ai;
        if (state.model != null) state.model.discard();
        if (quest.level != null) removeGlyph(quest.level, state);
        state.minions.forEach(Entity::discard);
        state.minions.clear();
        state.fireballs.forEach(Entity::discard);
        state.fireballs.clear();
        if (quest.level != null) {
            for (Timed web : state.webs) removeWeb(quest.level, web.pos);
        }
        state.webs.clear();
        state.fires.clear();
    }

    /** How much of each hit gets through the boss's defences. */
    static float damageTaken(Slayers.Quest quest) {
        State state = quest.ai;
        float taken = 1.0f;
        if (quest.type == SlayerType.BLAZE) {
            float lost = 1.0f - quest.boss.getHealth() / quest.boss.getMaxHealth();
            taken *= 1.0f - Math.min(0.65f, lost / 2.0f); // 1% less per 2% lost, at most 65%
            if (state.miniboss != null && state.miniboss.isAlive()) taken *= 0.1f;
        }
        if (quest.type == SlayerType.SKELETON && state.casting > 0) taken *= 0.25f;
        return taken;
    }

    /** Whether a player's hit lands at all. */
    static boolean takesHit(Slayers.Quest quest, ServerPlayer player) {
        State state = quest.ai;
        Mob boss = quest.boss;
        if (state.invincible > 0) return false;
        if (state.hits > 0) {
            state.hits--;
            if (quest.bar != null) BossBar.update(quest.bar, boss, quest.type, quest.tier, state.hits);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                    state.hits == 0 ? "Hit shield broken!" : "Hit shield: " + state.hits + " hits left"));
            return false;
        }
        if (quest.type == SlayerType.SKELETON && boss.getRandom().nextFloat() < DODGE[quest.tier - 1]) {
            Vec3 away = flat(boss.position().subtract(player.position())).normalize();
            boss.setDeltaMovement(away.scale(0.9).add(0, 0.3, 0)); // about 3 blocks
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Missed me!"));
            return false;
        }
        return true;
    }

    /** Tier 4 Undying Archer: an arrow that hits comes back for a quarter of the damage. */
    static void afterArrow(Slayers.Quest quest, ServerPlayer player) {
        if (quest.type != SlayerType.SKELETON || quest.tier < 4) return;
        quest.ai.returning.add(new Returning());
    }

    // ---------- shared helpers ----------

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    private static Vec3 aim(Mob boss, ServerPlayer player) {
        return new Vec3(player.getX() - boss.getX(), player.getY(0.5) - boss.getEyeY(), player.getZ() - boss.getZ());
    }

    private static void face(Mob boss, float yaw) {
        boss.setYRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
    }

    private static float yawTo(Vec3 direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    private static void sound(ServerLevel level, Entity at, net.minecraft.sounds.SoundEvent sound, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.HOSTILE, 1.0f, pitch);
    }

    private static float healthFraction(Mob boss) {
        return boss.getHealth() / boss.getMaxHealth();
    }

    private static void push(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void chase(Mob boss, ServerPlayer player) {
        face(boss, yawTo(aim(boss, player)));
        if (boss.tickCount % 5 == 0) boss.getNavigation().moveTo(player, 1.0);
    }

    private static void melee(Slayers.Quest quest, ServerPlayer player, int every) {
        if (quest.ai.swing > 0) return;
        double reach = 1.6 + quest.boss.getBbWidth() / 2;
        if (quest.boss.distanceToSqr(player) > reach * reach) return;
        quest.ai.swing = every;
        quest.boss.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        Slayers.hurt(player, quest.boss, quest.damage());
    }

    private static Mob summon(Slayers.Quest quest, String kind, Vec3 at) {
        if (!(Projectiles.create(quest.level, kind) instanceof Mob mob)) return null;
        mob.setPos(at.x, at.y, at.z);
        mob.setBaby(false);
        quest.level.addFreshEntity(mob);
        quest.ai.minions.add(mob);
        quest.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 20, 0.3, 0.5, 0.3, 0.05);
        return mob;
    }

    // ---------- every tick ----------

    static void tick(Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;
        ServerLevel level = quest.level;
        state.age++;
        if (state.swing > 0) state.swing--;
        tickHazards(quest, player);
        state.minions.removeIf(minion -> !minion.isAlive());
        for (Mob minion : state.minions) minion.setTarget(player);

        if (boss.distanceToSqr(player) > 24 * 24) {
            boss.teleportTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
            state.lastSpot = null;
        }
        if (state.model != null) state.model.update(boss);
        if (Stuns.isStunned(boss)) return;

        switch (quest.type) {
            case ZOMBIE -> zombie(level, quest, player);
            case SPIDER -> spider(level, quest, player);
            case SKELETON -> skeleton(level, quest, player);
            case ENDERMAN -> enderman(level, quest, player);
            case BLAZE -> blaze(level, quest, player);
        }
    }

    private static void zombie(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;

        if (state.invincible > 0) { // Enrager: spinning
            state.invincible--;
            boss.getNavigation().stop();
            face(boss, state.invincible * 40f);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, boss.getX(), boss.getY() + 2, boss.getZ(), 1,
                    0.6, 0.5, 0.6, 0);
            return;
        }
        if (quest.tier >= 3 && !state.enraged && healthFraction(boss) <= 0.5f) {
            state.enraged = true;
            state.invincible = 60;
            boss.heal((boss.getMaxHealth() - boss.getHealth()) * 0.15f);
            AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(speed.getBaseValue() * 2);
            sound(level, boss, SoundEvents.ZOMBIE_AMBIENT, 0.4f);
            return;
        }
        if (state.enraged && state.age % 20 == 0) boss.heal(boss.getMaxHealth() * 0.02f);

        if (quest.tier == 4 && !state.arisen && healthFraction(boss) <= 0.35f) {
            state.arisen = true;
            Vec3 back = flat(boss.position().subtract(player.position())).normalize();
            boss.setDeltaMovement(back.scale(0.9).add(0, 0.35, 0));
            Vec3 side = new Vec3(-back.z, 0, back.x).scale(2);
            for (Vec3 at : new Vec3[] {boss.position().add(side), boss.position().subtract(side)}) {
                Mob guard = summon(quest, "zombie", at);
                if (guard == null) continue;
                guard.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                guard.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                guard.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                guard.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            }
            return;
        }
        if (state.arisen && state.age % 40 == 0 && state.minions.size() < MAX_MINIONS) {
            summon(quest, "zombie", boss.position().add(boss.getRandom().nextInt(5) - 2, 0,
                    boss.getRandom().nextInt(5) - 2));
        }

        if (boss.onGround() || boss.getDeltaMovement().y > -0.2) chase(boss, player);
        int swing = ZOMBIE_SWING[quest.tier - 1];
        melee(quest, player, state.enraged ? Math.round(swing / 1.25f) : swing);
    }

    private static void spider(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;
        if (quest.tier >= 3) Stuns.HELD.add(player.getUUID()); // Hold Still
        AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        if (state.boost > 0 && --state.boost == 0 && speed != null) speed.removeModifier(BOOST);

        if (state.lunge > 0) {
            state.lunge--;
            // A fixed arc that ends just past where the player was
            boss.setDeltaMovement(state.lungeStep.x, state.lunge >= 5 ? 0.28 : -0.28, state.lungeStep.z);
            face(boss, yawTo(state.lungeStep));
            if (state.lungeStep.y == 0 && boss.getBoundingBox().inflate(0.4).intersects(player.getBoundingBox())) {
                state.lungeStep = new Vec3(state.lungeStep.x, 1, state.lungeStep.z); // marks that it has hit
                Slayers.hurt(player, boss, quest.tier == 2 ? 12 : quest.tier == 3 ? 14 : 18, true);
                push(player, flat(player.position().subtract(boss.position())).normalize().scale(1.4).add(0, 0.5, 0));
            }
            if (state.lunge == 0 && speed != null) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(BOOST, 0.75,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                state.boost = 40;
            }
            return;
        }

        chase(boss, player);
        melee(quest, player, 20);
        if (state.lungeWait > 0) state.lungeWait--;
        if (state.webWait > 0) state.webWait--;

        if (quest.tier >= 2 && state.lungeWait == 0 && boss.onGround()) {
            state.lungeWait = 60 + boss.getRandom().nextInt(41); // 3 to 5 seconds
            state.webWait = Math.max(state.webWait, 30);
            Vec3 toPlayer = flat(player.position().subtract(boss.position()));
            double distance = Math.min(16, toPlayer.length() + 1.5);
            state.lungeStep = toPlayer.normalize().scale(distance / 10);
            state.lunge = 10;
            boss.getNavigation().stop();
            sound(level, boss, SoundEvents.ENDERMAN_TELEPORT, 0.5f);
        } else if (state.webWait == 0) {
            state.webWait = 120;
            state.lungeWait = Math.max(state.lungeWait, 30);
            throwWebs(level, quest, player);
        }
    }

    private static void throwWebs(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        int amount = boss.getRandom().nextInt(100) == 0 ? 7 : 2 + boss.getRandom().nextInt(3);
        BlockState web = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("minecraft", "cobweb"))
                .defaultBlockState();
        int placed = 0;
        for (int attempt = 0; attempt < 40 && placed < amount; attempt++) {
            BlockPos pos = player.blockPosition().offset(boss.getRandom().nextInt(5) - 2, 0,
                    boss.getRandom().nextInt(5) - 2);
            if (!level.getBlockState(pos).isAir()) continue; // never replaces anything
            level.setBlockAndUpdate(pos, web);
            quest.ai.webs.add(new Timed(pos, 160));
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    8, 0.2, 0.2, 0.2, 0.02);
            placed++;
        }
        sound(level, boss, SoundEvents.ARROW_SHOOT, 0.5f);
    }

    private static void removeWeb(ServerLevel level, BlockPos pos) {
        if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath().equals("cobweb")) {
            level.removeBlock(pos, false);
        }
    }

    private static void skeleton(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;
        Vec3 toPlayer = aim(boss, player);
        double distance = Math.sqrt(boss.distanceToSqr(player));

        if (quest.tier >= 3) {
            if (state.casting > 0) { // Sentry Turret
                state.casting--;
                boss.getNavigation().stop();
                boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
                float angle = state.casting * 11f;
                face(boss, angle * 3);
                if (state.casting < 60 && state.casting % 3 == 0) {
                    // Aim each arrow down to the player's height at the player's distance
                    Vec3 gap = flat(player.position().subtract(boss.position()));
                    double range = Math.max(2.0, gap.length());
                    double rise = (player.getY(0.5) - boss.getEyeY()) / range + range * 0.011;
                    for (int arrow = 0; arrow < 3; arrow++) {
                        double radians = Math.toRadians(angle + arrow * 120);
                        Projectiles.shoot(level, boss, "arrow",
                                new Vec3(-Math.sin(radians), rise, Math.cos(radians)), 1.5f, 0.5f);
                    }
                    sound(level, boss, SoundEvents.ARROW_SHOOT, 1.3f);
                }
                return;
            }
            if (--state.abilityWait <= 0) {
                state.abilityWait = ABILITY_EVERY;
                state.casting = 70; // half a second of warning before the arrows
                return;
            }
        }

        face(boss, yawTo(toPlayer));
        // Keeps running: closes in from far away, otherwise circles the player
        if (boss.tickCount % 8 == 0) {
            if (distance > 12 || !boss.hasLineOfSight(player)) {
                boss.getNavigation().moveTo(player, 1.0);
            } else {
                if (boss.getRandom().nextInt(8) == 0) state.strafe = -state.strafe;
                double around = Math.atan2(boss.getZ() - player.getZ(), boss.getX() - player.getX())
                        + 0.8 * state.strafe;
                boss.getNavigation().moveTo(player.getX() + Math.cos(around) * 8, player.getY(),
                        player.getZ() + Math.sin(around) * 8, 1.0);
            }
        }
        if (state.dodgeWait > 0) state.dodgeWait--;
        if (distance < 5 && state.dodgeWait == 0 && boss.onGround() && boss.getRandom().nextInt(10) == 0) {
            Vec3 away = flat(toPlayer).normalize().scale(-1);
            Vec3 side = new Vec3(-away.z, 0, away.x).scale(boss.getRandom().nextBoolean() ? 0.45 : -0.45);
            boss.setDeltaMovement(away.scale(0.55).add(side).add(0, 0.35, 0));
            state.dodgeWait = 60;
        }
        if (++state.shot >= SKELETON_SHOT && boss.hasLineOfSight(player)) {
            state.shot = 0;
            Projectiles.shoot(level, boss, "arrow", toPlayer.add(0, flat(toPlayer).length() * 0.15, 0), 1.7f, 3.0f);
            sound(level, boss, SoundEvents.ARROW_SHOOT, 0.9f);
        }
    }

    private static void enderman(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;

        // Undo the random blinking endermen do by themselves
        if (state.lastSpot != null && boss.position().distanceToSqr(state.lastSpot) > 9) {
            boss.setPos(state.lastSpot.x, state.lastSpot.y, state.lastSpot.z);
        }
        if (quest.tier >= 2 && state.age % 20 == 0) { // Soul Squeeze, without the hurt flash
            float drain = SOUL_SQUEEZE[quest.tier - 1];
            if (!player.isCreative() && player.getHealth() > drain) player.setHealth(player.getHealth() - drain);
            else Slayers.hurt(player, boss, drain);
        }
        if (quest.tier >= 3 && !state.secondShield && healthFraction(boss) <= 0.5f) {
            state.secondShield = true;
            state.hits = HIT_SHIELD[quest.tier - 1];
        }
        if (quest.tier == 4) { // Outburst at 80, 60, 40 and 20% health
            int reached = (int) ((1.0f - healthFraction(boss)) * 5);
            if (reached > state.outbursts && state.casting == 0) {
                state.outbursts = reached;
                state.casting = 40;
            }
            if (state.casting > 0) {
                boss.getNavigation().stop();
                boss.setDeltaMovement(0, 0, 0);
                level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 2, boss.getZ(), 20,
                        0.8, 1.2, 0.8, 0.2);
                if (--state.casting == 0) {
                    level.sendParticles(ParticleTypes.WITCH, boss.getX(), boss.getY() + 1, boss.getZ(),
                            200, 3.0, 1.0, 3.0, 0.05);
                    sound(level, boss, SoundEvents.WITHER_SHOOT, 0.4f);
                    if (boss.distanceToSqr(player) < 64) {
                        Slayers.hurt(player, boss, 12, true);
                        push(player, flat(player.position().subtract(boss.position())).normalize()
                                .scale(2.0).add(0, 0.6, 0));
                        Stuns.stun(player, 50);
                    }
                }
                state.lastSpot = boss.position();
                return;
            }
        }

        if (quest.tier == 4 && state.secondShield && state.hits == 0) glyph(level, quest, player);

        // Blink 1 block behind: from 2 seconds on, a 25% roll each second, certain at 5
        state.blinkWait++;
        if (state.blinkWait >= 40 && state.blinkWait % 20 == 0
                && (state.blinkWait >= 100 || boss.getRandom().nextFloat() < 0.25f)) {
            state.blinkWait = 0;
            Vec3 spot = player.position().add(flat(player.getLookAngle()).normalize().scale(-1.3));
            if (!level.noCollision(boss, boss.getBoundingBox().move(spot.subtract(boss.position())))) {
                spot = player.position();
            }
            boss.teleportTo(spot.x, spot.y, spot.z);
            sound(level, boss, SoundEvents.ENDERMAN_TELEPORT, 0.8f);
        } else {
            chase(boss, player);
        }
        melee(quest, player, 20);
        state.lastSpot = boss.position();
    }

    /** Tier 4: holds a beacon, throws it, and explodes it unless it is right clicked in time. */
    private static void glyph(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;
        if (state.glyph != null && state.glyphFlight == 0) { // armed
            state.glyphFuse--;
            if (state.glyphFuse % 20 == 0) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                        "YANG GLYPH: " + (state.glyphFuse / 20) + "s - right click it!"));
                sound(level, boss, SoundEvents.ARROW_SHOOT, 2.0f);
            }
            level.sendParticles(ParticleTypes.PORTAL, state.glyph.getX() + 0.5, state.glyph.getY() + 1.2,
                    state.glyph.getZ() + 0.5, 6, 0.2, 0.6, 0.2, 0.1);
            if (state.glyphFuse <= 0) {
                removeGlyph(level, state);
                state.glyphWait = 200 + boss.getRandom().nextInt(41);
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1, player.getZ(),
                        6, 0.5, 0.5, 0.5, 0);
                Slayers.blast(player, 180); // 90 hearts
            }
        } else if (state.glyphFlight > 0) {
            state.glyphFlight--;
            double progress = 1.0 - state.glyphFlight / 15.0;
            Vec3 spot = state.glyphFrom.lerp(Vec3.atCenterOf(state.glyph), progress)
                    .add(0, Math.sin(Math.PI * progress) * 3, 0);
            if (state.beacon != null) state.beacon.setPos(spot.x, spot.y, spot.z);
            if (state.glyphFlight == 0) {
                if (state.beacon != null) state.beacon.discard();
                state.beacon = null;
                if (!level.getBlockState(state.glyph).isAir()) {
                    state.glyph = null;
                    state.glyphWait = 40;
                    return;
                }
                level.setBlockAndUpdate(state.glyph, BuiltInRegistries.BLOCK
                        .getValue(Identifier.fromNamespaceAndPath("minecraft", "beacon")).defaultBlockState());
                state.glyphFuse = 100;
            }
        } else if (state.glyphHold > 0) {
            state.glyphHold--;
            Vec3 hand = boss.position().add(0, boss.getBbHeight() + 0.5, 0);
            if (state.beacon != null) state.beacon.setPos(hand.x, hand.y, hand.z);
            if (state.glyphHold == 0) {
                state.glyph = glyphSpot(level, boss);
                if (state.glyph == null) {
                    if (state.beacon != null) state.beacon.discard();
                    state.beacon = null;
                    state.glyphWait = 40;
                } else {
                    state.glyphFrom = hand;
                    state.glyphFlight = 15;
                }
            }
        } else if (--state.glyphWait <= 0) {
            state.glyphHold = 50;
            state.beacon = BossModel.display(level, boss.position(), "minecraft:beacon");
        }
    }

    /** A free block with ground under it, within 8 blocks of the boss. */
    private static BlockPos glyphSpot(ServerLevel level, Mob boss) {
        for (int attempt = 0; attempt < 60; attempt++) {
            BlockPos pos = boss.blockPosition().offset(boss.getRandom().nextInt(17) - 8,
                    boss.getRandom().nextInt(5) - 2, boss.getRandom().nextInt(17) - 8);
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) return pos;
        }
        return null;
    }

    static void removeGlyph(ServerLevel level, State state) {
        if (state.beacon != null) state.beacon.discard();
        state.beacon = null;
        if (state.glyph != null && BuiltInRegistries.BLOCK.getKey(level.getBlockState(state.glyph).getBlock())
                .getPath().equals("beacon")) {
            level.removeBlock(state.glyph, false);
        }
        state.glyph = null;
        state.glyphFlight = 0;
    }

    private static void blaze(ServerLevel level, Slayers.Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        State state = quest.ai;
        Vec3 toPlayer = aim(boss, player);
        if (state.maelstromLock > 0) state.maelstromLock--;

        // For the Demonlord! at 66% and 33% health
        if (quest.tier == 4 && state.demonlords < 2
                && healthFraction(boss) <= 1.0f - 0.33f * (state.demonlords + 1)) {
            state.demonlords++;
            state.maelstromLock = 140;
            if (state.casting > 0) { // cancel Maelstrom and come down
                state.casting = 0;
                boss.teleportTo(boss.getX(), player.getY() + 0.5, boss.getZ());
            }
            state.miniboss = summon(quest, "blaze", boss.position().add(2, 0, 2));
            if (state.miniboss != null) {
                set(state.miniboss, Attributes.MAX_HEALTH, 100);
                state.miniboss.setHealth(100);
                state.miniboss.setCustomName(net.minecraft.network.chat.Component.literal("Demon Miniboss"));
                state.miniboss.setCustomNameVisible(true);
            }
        }

        if (quest.tier >= 3 && state.age % 8 == 0) { // Pyromaniac: flames that never damage blocks
            BlockPos pos = boss.blockPosition();
            for (int k = 0; k < 4 && level.getBlockState(pos.below()).isAir(); k++) pos = pos.below();
            state.fires.add(new Timed(pos, 100));
        }

        if (quest.tier >= 2) {
            if (state.casting > 0) { // Maelstrom: rise 5 blocks, then fireballs for 4 seconds
                state.casting--;
                face(boss, yawTo(toPlayer));
                boss.setDeltaMovement(0, state.casting > 80 ? 0.25 : 0.03, 0);
                if (state.casting <= 80 && state.casting > 0 && state.casting % 10 == 0) {
                    Projectile ball = Projectiles.shoot(level, boss, "fireball", toPlayer.normalize(), 0.9f, 4.0f);
                    if (ball != null) {
                        // Start clear of the boss's own body, or the fireball hits it
                        Vec3 start = boss.getEyePosition().add(toPlayer.normalize().scale(2.5));
                        ball.setPos(start.x, start.y, start.z);
                        state.fireballs.add(ball);
                    }
                    sound(level, boss, SoundEvents.WITHER_SHOOT, 1.2f);
                }
                if (state.casting == 0) boss.teleportTo(boss.getX(), player.getY() + 0.5, boss.getZ());
                return;
            }
            if (state.abilityWait > 0) state.abilityWait--;
            if (state.abilityWait == 0 && state.maelstromLock == 0) {
                state.abilityWait = ABILITY_EVERY;
                state.casting = 100;
                return;
            }
        }

        Vec3 flatVector = flat(toPlayer);
        double distance = flatVector.length();
        Vec3 forward = distance > 0.1 ? flatVector.normalize() : Vec3.ZERO;
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        if (boss.getRandom().nextInt(50) == 0) state.strafe = -state.strafe;
        double speed = boss.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double height = player.getY() + 1.5 - boss.getY();
        Vec3 wanted = forward.scale(distance > 3 ? speed : 0).add(side.scale(state.strafe * speed * 0.45));
        Vec3 moved = boss.getDeltaMovement().scale(0.6).add(wanted.scale(0.4));
        // Height is set directly so it stays 1 to 2 blocks above the player's feet
        boss.setDeltaMovement(moved.x, Math.max(-0.4, Math.min(0.4, height * 0.25)), moved.z);
        if (Math.abs(height) > 6) boss.teleportTo(boss.getX(), player.getY() + 1.5, boss.getZ());
        face(boss, yawTo(toPlayer));

        state.shot++;
        if (state.shot == 6 || state.shot == 12 || state.shot == 18) {
            Projectiles.shoot(level, boss, "small_fireball", toPlayer.normalize(), 0.9f, 3.0f);
            sound(level, boss, SoundEvents.WITHER_SHOOT, 1.6f);
        }
        if (state.shot >= BLAZE_CYCLE) state.shot = 0;
        melee(quest, player, 20);
    }

    /** Webs, flames, ghast fireballs and returning arrows. */
    private static void tickHazards(Slayers.Quest quest, ServerPlayer player) {
        State state = quest.ai;
        ServerLevel level = quest.level;
        state.webs.removeIf(web -> {
            if (--web.left > 0) return false;
            removeWeb(level, web.pos);
            return true;
        });
        state.fires.removeIf(fire -> {
            double x = fire.pos.getX() + 0.5;
            double y = fire.pos.getY();
            double z = fire.pos.getZ() + 0.5;
            if (fire.left % 4 == 0) level.sendParticles(ParticleTypes.FLAME, x, y + 0.1, z, 4, 0.3, 0.05, 0.3, 0.005);
            if (player.distanceToSqr(x, y, z) < 0.8) player.igniteForSeconds(3);
            return --fire.left <= 0;
        });
        // Ghast fireballs burst just before impact, so they hurt players and never break blocks
        state.fireballs.removeIf(ball -> {
            if (ball.isRemoved()) return true;
            Vec3 ahead = ball.position().add(ball.getDeltaMovement().scale(2));
            boolean near = player.getBoundingBox().inflate(1.2).contains(ahead)
                    || player.getBoundingBox().inflate(1.2).contains(ball.position());
            boolean wall = !level.getBlockState(BlockPos.containing(ahead)).isAir();
            if (!near && !wall && ball.tickCount < 80) return false;
            level.sendParticles(ParticleTypes.EXPLOSION, ball.getX(), ball.getY(), ball.getZ(), 3, 0.4, 0.4, 0.4, 0);
            sound(level, ball, SoundEvents.WITHER_SHOOT, 0.6f);
            if (player.distanceToSqr(ball) < 9) Slayers.hurt(player, quest.boss, quest.damage());
            ball.discard();
            return true;
        });
        state.returning.removeIf(arrow -> {
            double progress = arrow.left / 6.0;
            Vec3 spot = quest.boss.getEyePosition().lerp(player.getEyePosition(), progress);
            level.sendParticles(ParticleTypes.CRIT, spot.x, spot.y - 0.4, spot.z, 4, 0.05, 0.05, 0.05, 0);
            if (--arrow.left > 0) return false;
            Slayers.hurt(player, quest.boss, quest.damage() * 0.25f);
            return true;
        });
    }
}
