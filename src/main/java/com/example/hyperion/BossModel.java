package com.example.hyperion;

import com.example.hyperion.mixin.DisplayInvoker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A boss's custom body: item displays, one per body part, moved to follow the invisible mob.
 * Offsets are in blocks (right, up, forward) and pitch and yaw in degrees.
 */
public final class BossModel {
    private enum Move { STILL, SWING, REACH, SKITTER, ORBIT }

    private record Part(String model, double right, double up, double forward, Move move, float phase, float pitch) {}

    private final List<Part> parts;
    private final List<Entity> displays = new ArrayList<>();
    private float walk;
    private float stride;
    private Vec3 last;
    private int age;

    private BossModel(List<Part> parts) {
        this.parts = parts;
    }

    private static Part part(String model, double right, double up, double forward, Move move, float phase,
                             float pitch) {
        return new Part(model, right, up, forward, move, phase, pitch);
    }

    private static List<Part> partsFor(SlayerType type) {
        List<Part> list = new ArrayList<>();
        switch (type) {
            case ZOMBIE -> {
                list.add(part("zombie_leg", -0.22, 1.1, 0, Move.SWING, 0, 0));
                list.add(part("zombie_leg", 0.22, 1.1, 0, Move.SWING, 1, 0));
                list.add(part("zombie_torso", 0, 1.62, 0, Move.STILL, 0, 8));
                list.add(part("zombie_arm", -0.58, 2.05, 0, Move.REACH, 0, -80));
                list.add(part("zombie_arm", 0.58, 2.05, 0, Move.REACH, 1, -95));
                list.add(part("zombie_head", 0, 2.5, 0.08, Move.STILL, 0, 6));
            }
            case SKELETON -> {
                list.add(part("skeleton_leg", -0.18, 1.2, 0, Move.SWING, 0, 0));
                list.add(part("skeleton_leg", 0.18, 1.2, 0, Move.SWING, 1, 0));
                list.add(part("skeleton_torso", 0, 1.72, 0, Move.STILL, 0, 0));
                list.add(part("skeleton_cape", 0, 2.2, -0.2, Move.STILL, 0, 12));
                list.add(part("skeleton_arm", -0.46, 2.1, 0, Move.REACH, 0, -55));
                list.add(part("skeleton_bow_arm", 0.46, 2.1, 0, Move.STILL, 0, -90));
                list.add(part("skeleton_head", 0, 2.58, 0, Move.STILL, 0, 0));
            }
            case ENDERMAN -> {
                list.add(part("enderman_leg", -0.24, 1.5, 0, Move.SWING, 0, 0));
                list.add(part("enderman_leg", 0.24, 1.5, 0, Move.SWING, 1, 0));
                list.add(part("enderman_torso", 0, 2.12, 0, Move.STILL, 0, 6));
                list.add(part("enderman_arm", -0.62, 2.68, 0, Move.REACH, 0, -35));
                list.add(part("enderman_arm", 0.62, 2.68, 0, Move.REACH, 1, -35));
                list.add(part("enderman_arm", -0.44, 2.18, 0.05, Move.REACH, 1, -65));
                list.add(part("enderman_arm", 0.44, 2.18, 0.05, Move.REACH, 0, -65));
                list.add(part("enderman_head", 0, 3.1, 0.05, Move.STILL, 0, 4));
            }
            case SPIDER -> {
                list.add(part("spider_abdomen", 0, 0.85, -0.85, Move.STILL, 0, -8));
                list.add(part("spider_thorax", 0, 0.68, 0, Move.STILL, 0, 0));
                list.add(part("spider_head", 0, 0.7, 0.68, Move.STILL, 0, 4));
                for (int k = 0; k < 4; k++) {
                    double forward = 0.36 - k * 0.24;
                    list.add(part("spider_leg_right", 0.3, 0.7, forward, Move.SKITTER, k % 2, 35 - k * 23));
                    list.add(part("spider_leg_left", -0.3, 0.7, forward, Move.SKITTER, (k + 1) % 2, -35 + k * 23));
                }
            }
            case BLAZE -> {
                list.add(part("blaze_head", 0, 2.15, 0, Move.STILL, 0, 0));
                list.add(part("blaze_armor", 0, 1.5, 0, Move.STILL, 0, 0));
                list.add(part("blaze_core", 0, 0.85, 0, Move.STILL, 0, 0));
                for (int k = 0; k < 4; k++) {
                    list.add(part("blaze_rod", 0.85, 1.5, 0, Move.ORBIT, k * 0.5f, 0));
                    list.add(part("blaze_rod", 0.55, 0.7, 0, Move.ORBIT, k * 0.5f + 0.25f, 0));
                }
            }
        }
        return list;
    }

    /** One floating item, used for body parts and the Yang Glyph. */
    public static Entity display(ServerLevel level, Vec3 at, String itemOrModel) {
        Entity display = Projectiles.create(level, "item_display");
        if (display == null) return null;
        ItemStack stack;
        if (itemOrModel.startsWith("minecraft:")) {
            stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemOrModel)));
        } else {
            stack = new ItemStack(Items.PAPER);
            stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, itemOrModel));
        }
        var slot = display.getSlot(0);
        if (slot != null) slot.set(stack);
        ((DisplayInvoker) display).hyperion$setMoveSmoothing(2);
        display.setPos(at.x, at.y, at.z);
        level.addFreshEntity(display);
        return display;
    }

    public static BossModel create(ServerLevel level, Mob boss, SlayerType type) {
        BossModel model = new BossModel(partsFor(type));
        for (Part part : model.parts) {
            model.displays.add(display(level, boss.position(), "boss/" + part.model()));
        }
        model.last = boss.position();
        model.update(boss);
        return model;
    }

    public void update(Mob boss) {
        age++;
        Vec3 position = boss.position();
        double moved = Math.min(0.6, Math.hypot(position.x - last.x, position.z - last.z));
        last = position;
        walk += (float) (moved * 2.6);
        stride += ((float) Math.min(1.0, moved * 7) - stride) * 0.3f;

        float yaw = boss.yBodyRot;
        double radians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(radians), 0, Math.cos(radians));
        Vec3 right = new Vec3(-Math.cos(radians), 0, -Math.sin(radians));
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (i >= displays.size()) return;
            Entity display = displays.get(i);
            if (display == null) continue;
            double side = part.right();
            double ahead = part.forward();
            double up = part.up() + Math.sin(age * 0.1) * 0.03;
            float partYaw = yaw;
            float pitch = part.pitch();
            float cycle = (float) Math.sin(walk + part.phase() * Math.PI);
            switch (part.move()) {
                case SWING -> {
                    pitch += cycle * 40 * stride;
                    up = part.up();
                }
                case REACH -> pitch += (float) (Math.sin(age * 0.12 + part.phase() * 3) * 6) + cycle * 14 * stride;
                case SKITTER -> {
                    // For spider legs the last number is which way the leg points
                    pitch = 0;
                    partYaw = yaw + part.pitch() + cycle * 22 * stride;
                    up = part.up() + Math.max(0, cycle) * 0.14 * stride;
                }
                case ORBIT -> {
                    double angle = age * 0.09 + part.phase() * Math.PI;
                    side = Math.cos(angle) * part.right();
                    ahead = Math.sin(angle) * part.right();
                    up += Math.sin(age * 0.15 + part.phase() * 7) * 0.18;
                }
                default -> { }
            }
            Vec3 spot = position.add(right.scale(side)).add(forward.scale(ahead)).add(0, up, 0);
            display.setPos(spot.x, spot.y, spot.z);
            display.setYRot(partYaw);
            display.setXRot(pitch);
        }
    }

    public void discard() {
        for (Entity display : displays) {
            if (display != null) display.discard();
        }
        displays.clear();
    }
}
