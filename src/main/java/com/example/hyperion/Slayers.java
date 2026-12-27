package com.example.hyperion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Runs slayer quests: counting kills, spawning the boss, and rewards. */
public final class Slayers {
    private static final int[] KILLS = {5, 8, 12, 16};
    private static final int SPAWN_DELAY = 40;        // 2 seconds
    private static final int TIME_LIMIT = 20 * 180;   // 3 minutes
    private static final float RARE_CHANCE = 0.01f;

    static final class Quest {
        final SlayerType type;
        final int tier;
        int kills;
        int spawnTimer = -1;
        int timeLeft;
        ServerLevel level;
        Vec3 spawnAt;
        Mob boss;
        Entity bar;
        ServerPlayer player;
        String failed;
        final BossAI.State ai = new BossAI.State();

        Quest(SlayerType type, int tier) {
            this.type = type;
            this.tier = tier;
        }

        float damage() {
            return type.damage[tier - 1] * 2;
        }

        void removeBoss() {
            if (bar != null) bar.discard();
            if (boss != null) boss.discard();
            BossAI.cleanUp(this);
        }
    }

    // Quests are not saved: leaving the game fails the quest
    private static final Map<UUID, Quest> QUESTS = new HashMap<>();
    /** True while a boss ability is dealing its own damage, so it isn't replaced by the tier damage. */
    private static boolean ownDamage;

    public static boolean active(UUID player) {
        return QUESTS.containsKey(player);
    }

    public static void start(ServerPlayer player, SlayerType type, int tier) {
        if (QUESTS.containsKey(player.getUUID()) || tier > SlayerData.beaten(player, type) + 1) return;
        QUESTS.put(player.getUUID(), new Quest(type, tier));
        player.sendSystemMessage(Component.literal("Slayer quest started: kill " + KILLS[tier - 1] + " "
                + type.title + " mobs").withStyle(ChatFormatting.GOLD));
    }

    public static void cancel(ServerPlayer player) {
        Quest quest = QUESTS.remove(player.getUUID());
        if (quest != null) quest.removeBoss();
    }

    /** Damage dealt by a boss ability, in health points. */
    static void hurt(ServerPlayer player, Mob boss, float amount) {
        hurt(player, boss, amount, false);
    }

    static void hurt(ServerPlayer player, Mob boss, float amount, boolean heavy) {
        if (!(player.level() instanceof ServerLevel level)) return;
        ownDamage = true;
        if (heavy) player.invulnerableTime = 0;
        player.hurtServer(level, level.damageSources().mobAttack(boss), amount);
        ownDamage = false;
    }

    /** Each blocked Headhunter hit takes a fifth of a full shield's durability. */
    private static void breakShield(ServerPlayer player) {
        ItemStack shield = player.getItemBlockingWith();
        if (shield == null || shield.isEmpty()) return;
        EquipmentSlot slot = player.getUsedItemHand() == InteractionHand.OFF_HAND
                ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        shield.hurtAndBreak(Math.max(1, shield.getMaxDamage() / 5), player, slot);
    }

    /** The Yang Glyph's explosion: ignores armor. */
    static void blast(ServerPlayer player, float amount) {
        if (!(player.level() instanceof ServerLevel level)) return;
        ownDamage = true;
        player.invulnerableTime = 0;
        player.hurtServer(level, level.damageSources().magic(), amount);
        ownDamage = false;
    }

    public static void initialize() {
        // Right clicking a glyph defuses it instead of opening the beacon menu
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            for (Quest quest : QUESTS.values()) {
                if (quest.level != level || quest.ai.glyph == null || quest.ai.glyphFlight > 0
                        || !quest.ai.glyph.equals(hit.getBlockPos())) continue;
                if (player instanceof ServerPlayer) {
                    BossAI.removeGlyph(quest.level, quest.ai);
                    quest.ai.glyphWait = 200 + quest.level.getRandom().nextInt(41);
                    player.sendOverlayMessage(Component.literal("Glyph defused!"));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        // Glyphs can't be mined for a free beacon
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            for (Quest quest : QUESTS.values()) {
                if (quest.level == level && pos.equals(quest.ai.glyph)) return false;
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(Slayers::onDeath);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Slayers::allowDamage);
        ServerTickEvents.END_SERVER_TICK.register(Slayers::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            QUESTS.values().forEach(Quest::removeBoss);
            QUESTS.clear();
        });
    }

    private static Quest questOfBoss(Entity entity) {
        for (Quest quest : QUESTS.values()) {
            if (quest.boss == entity) return quest;
        }
        return null;
    }

    private static Quest questOfMinion(Entity entity) {
        for (Quest quest : QUESTS.values()) {
            if (quest.ai.minions.contains(entity)) return quest;
        }
        return null;
    }

    /** Armor, turret and miniboss damage reductions. Called for every hit on anything. */
    public static float reduce(LivingEntity victim, float amount) {
        Quest quest = questOfBoss(victim);
        return quest == null ? amount : amount * BossAI.damageTaken(quest);
    }

    private static void onDeath(LivingEntity dead, DamageSource source) {
        if (!(dead.level() instanceof ServerLevel level)) return;

        Quest owned = questOfBoss(dead);
        if (owned != null) {
            ServerPlayer player = owned.player;
            QUESTS.values().remove(owned);
            if (owned.bar != null) owned.bar.discard();
            BossAI.cleanUp(owned);
            if (player != null) reward(level, player, owned, dead);
            return;
        }
        if (questOfMinion(dead) != null) return; // summoned helpers don't count as kills

        if (dead instanceof ServerPlayer player && QUESTS.containsKey(player.getUUID())) {
            QUESTS.get(player.getUUID()).failed = "you died";
            return;
        }

        if (!(source.getEntity() instanceof ServerPlayer player)) return;
        Quest quest = QUESTS.get(player.getUUID());
        if (quest == null || quest.kills >= KILLS[quest.tier - 1]) return;
        String mob = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getPath();
        if (!quest.type.countedMobs.contains(mob)) return;

        quest.kills++;
        player.sendOverlayMessage(Component.literal(quest.type.title + " quest: " + quest.kills + "/"
                + KILLS[quest.tier - 1]));
        if (quest.kills == KILLS[quest.tier - 1]) {
            quest.level = level;
            quest.spawnAt = dead.position();
            quest.spawnTimer = SPAWN_DELAY;
            burst(level, quest.spawnAt);
        }
    }

    private static void burst(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y + 1, pos.z, 6, 0.6, 0.6, 0.6, 0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 1, pos.z, 80, 0.3, 0.6, 0.3, 0.15);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0f, 0.5f);
    }

    private static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) return true;

        // Bosses only take damage from players, so sun, water and falls don't matter
        Quest quest = questOfBoss(victim);
        if (quest != null) {
            return source.getEntity() instanceof ServerPlayer player && BossAI.takesHit(quest, player);
        }

        // Summoned zombies can't be hurt by their own side, and boss attacks use the tier's damage
        Entity attacker = source.getEntity();
        if (ownDamage || attacker == null || !(victim instanceof ServerPlayer player)) return true;
        Quest boss = questOfBoss(attacker);
        if (boss != null) {
            Entity direct = source.getDirectEntity();
            if (boss.type == SlayerType.ENDERMAN && direct == attacker && player.isBlocking()) {
                breakShield(player);
            }
            Vec3 before = player.getDeltaMovement();
            hurt(player, boss.boss, boss.damage());
            if (direct != attacker) { // arrows knock back half as far
                player.setDeltaMovement(before.lerp(player.getDeltaMovement(), 0.5));
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
            if (direct != null && direct != attacker) {
                direct.discard();
                BossAI.afterArrow(boss, player);
            }
            return false;
        }
        Quest minion = questOfMinion(attacker);
        if (minion != null && minion.type == SlayerType.BLAZE && attacker instanceof Mob mob) {
            hurt(player, mob, 10); // the miniboss: 5 hearts
            return false;
        }
        return true;
    }

    private static void spawn(Quest quest, ServerPlayer player) {
        Entity entity = Projectiles.create(quest.level, quest.type.entity);
        if (!(entity instanceof Mob mob)) {
            fail(player, "the boss could not spawn");
            return;
        }
        mob.setPos(quest.spawnAt.x, quest.spawnAt.y, quest.spawnAt.z);
        mob.setBaby(false);
        mob.setPersistenceRequired();
        quest.boss = mob;
        quest.player = player;
        BossAI.setUp(quest);
        quest.timeLeft = TIME_LIMIT;
        quest.level.addFreshEntity(mob);
        quest.bar = BossBar.create(quest.level, mob, quest.type, quest.tier);
    }

    private static void tick(MinecraftServer server) {
        Stuns.HELD.clear();
        for (Iterator<Map.Entry<UUID, Quest>> it = new ArrayList<>(QUESTS.entrySet()).iterator(); it.hasNext();) {
            Map.Entry<UUID, Quest> entry = it.next();
            Quest quest = entry.getValue();
            if (!QUESTS.containsKey(entry.getKey())) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                quest.removeBoss();
                QUESTS.remove(entry.getKey());
                continue;
            }
            quest.player = player;
            if (quest.failed != null) {
                fail(player, quest.failed);
                continue;
            }
            if (quest.spawnAt == null) continue;
            if (player.level() != quest.level) {
                fail(player, "you left the dimension");
            } else if (quest.spawnTimer > 0) {
                if (--quest.spawnTimer == 0) spawn(quest, player);
            } else if (quest.boss != null) {
                tickBoss(quest, player);
            }
        }
    }

    private static void tickBoss(Quest quest, ServerPlayer player) {
        Mob boss = quest.boss;
        if (boss.isRemoved()) {
            fail(player, "the boss was lost");
            return;
        }
        if (--quest.timeLeft <= 0) {
            fail(player, "time ran out");
            return;
        }
        BossAI.tick(quest, player);
        if (quest.failed != null) return; // an attack just killed the player
        if (quest.bar != null && quest.timeLeft % 2 == 0) {
            BossBar.update(quest.bar, boss, quest.type, quest.tier, quest.ai.hits);
        }
        if (quest.timeLeft % 20 == 0) {
            int seconds = quest.timeLeft / 20;
            player.sendOverlayMessage(Component.literal(quest.type.bossName() + ": " + (seconds / 60) + ":"
                    + String.format("%02d", seconds % 60) + " left"));
        }
    }

    private static void fail(ServerPlayer player, String reason) {
        cancel(player);
        player.sendSystemMessage(Component.literal("Slayer quest failed: " + reason).withStyle(ChatFormatting.RED));
    }

    private static void reward(ServerLevel level, ServerPlayer player, Quest quest, LivingEntity boss) {
        for (String entry : quest.type.drops[quest.tier - 1]) {
            String[] parts = entry.split(":");
            String namespace = parts.length == 3 ? parts[0] : "minecraft";
            drop(level, boss, namespace, parts[parts.length - 2], Integer.parseInt(parts[parts.length - 1]));
        }
        if (quest.tier == 4 && level.getRandom().nextFloat() < RARE_CHANCE) {
            drop(level, boss, HyperionMod.MOD_ID, quest.type.rareDrop, 1);
            player.sendSystemMessage(Component.literal("RARE DROP!").withStyle(ChatFormatting.GOLD));
        }
        // Tier 3 skeleton loot pool, which Tier 4 can also pull from
        if (quest.type == SlayerType.SKELETON && quest.tier >= 3 && level.getRandom().nextFloat() < 0.03f) {
            drop(level, boss, HyperionMod.MOD_ID, "handle_of_precision", 1);
            player.sendSystemMessage(Component.literal("RARE DROP! Handle of Precision").withStyle(ChatFormatting.GOLD));
        }
        // Add-ons such as Skynilla Runes list items in these tags: 2% from Tier 3 and 4 bosses
        if (quest.tier >= 3) {
            var pool = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "slayer_pool/" + quest.type.entity));
            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(pool)) {
                if (level.getRandom().nextFloat() >= 0.02f) continue;
                level.addFreshEntity(new ItemEntity(level, boss.getX(), boss.getY() + 0.5, boss.getZ(),
                        new ItemStack(holder.value())));
                player.sendSystemMessage(Component.literal("RARE DROP!").withStyle(ChatFormatting.GOLD));
            }
        }
        SlayerData.recordKill(player, quest.type, quest.tier);
        player.sendSystemMessage(Component.literal("Slayer quest complete! +" + SlayerData.TIER_XP[quest.tier - 1]
                + " " + quest.type.title + " XP. " + SlayerData.progress(SlayerData.xp(player, quest.type)))
                .withStyle(ChatFormatting.GREEN));
    }

    private static void drop(ServerLevel level, Entity at, String namespace, String name, int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath(namespace, name)), count);
        level.addFreshEntity(new ItemEntity(level, at.getX(), at.getY() + 0.5, at.getZ(), stack));
    }
}
