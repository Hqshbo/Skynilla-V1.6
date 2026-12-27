package com.example.hyperion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HyperionItem extends Item {
    // Balance settings
    private static final double WARP_DISTANCE = 8.0;
    private static final double IMPLOSION_RADIUS = 5.0;
    private static final float IMPLOSION_DAMAGE = 10.0f; // 5 hearts, Implosion alone
    private static final float IMPACT_DAMAGE = 20.0f;    // 10 hearts, Wither Impact
    private static final int COOLDOWN_TICKS = 30;        // 1.5 seconds
    private static final int IMPACT_COOLDOWN_TICKS = 24; // 1.2 seconds

    public HyperionItem(Item.Properties properties) {
        super(properties);
    }

    /** Shows the cooldown under the scroll list, so Energizer's effect is visible. */
    static void updateTooltip(ItemStack stack) {
        int scrolls = Scrolls.get(stack);
        if (scrolls == 0) return;
        int ticks = Enchants.abilityTicks(stack, scrolls == Scrolls.ALL ? IMPACT_COOLDOWN_TICKS : COOLDOWN_TICKS);
        List<Component> lore = new ArrayList<>(Scrolls.lore(scrolls));
        lore.add(Component.literal(Enchants.level(stack, Enchants.ENERGIZER_X) > 0 ? "No cooldown" : "Cooldown: " + (ticks / 20.0) + "s")
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)));
        ItemLore updated = new ItemLore(lore);
        if (!updated.equals(stack.get(DataComponents.LORE))) stack.set(DataComponents.LORE, updated);
    }

    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand,
                                                  ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() != newStack.getItem();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int scrolls = Scrolls.get(stack);
        if (scrolls == 0) return InteractionResult.PASS;

        if (level instanceof ServerLevel server) {
            if ((scrolls & Scrolls.SHADOW_WARP) != 0 && !Stuns.teleportBlocked(player)) Teleport.forward(server, player, WARP_DISTANCE);
            if ((scrolls & Scrolls.IMPLOSION) != 0) implode(server, player, scrolls == Scrolls.ALL ? IMPACT_DAMAGE : IMPLOSION_DAMAGE);
            if ((scrolls & Scrolls.WITHER_SHIELD) != 0) shield(server, player);
            Enchants.cooldown(player, stack,
                    scrolls == Scrolls.ALL ? IMPACT_COOLDOWN_TICKS : COOLDOWN_TICKS, true);
        }
        return InteractionResult.SUCCESS;
    }

    private void implode(ServerLevel level, Player player, float damage) {
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(IMPLOSION_RADIUS), e -> isTarget(player, e))) {
            target.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
        }
        // Particles and sound only, so no blocks are broken
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1, player.getZ(),
                8, 2.0, 0.8, 2.0, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    private void shield(ServerLevel level, Player player) {
        // Not refreshed while active, so it can't be spammed
        if (player.hasEffect(MobEffects.ABSORPTION)) return;
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
    }

    static boolean isTarget(Player player, LivingEntity e) {
        if (e == player || e instanceof Player || e instanceof ArmorStand || !e.isAlive()) return false;
        return !(e instanceof OwnableEntity pet && pet.getOwner() != null);
    }
}
