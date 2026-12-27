package com.example.hyperion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;

/** Enchanted materials and other recipes that need more than one item in a slot. */
public final class Enchanted {
    private static final int SLOTS = 5;
    private static final int ORE_PER_SLOT = 5;
    private static final int DROP_PER_SLOT = 10;
    private static final int CROP_PER_SLOT = 15;

    private static final String[] ORES = {"coal", "iron_ingot", "copper_ingot", "gold_ingot", "redstone", "lapis_lazuli", "diamond", "emerald", "quartz", "netherite_scrap"};
    private static final String[] DROPS = {"bone", "rotten_flesh", "ender_pearl", "string", "spider_eye", "gunpowder", "slime_ball", "magma_cream", "blaze_rod", "breeze_rod", "ghast_tear", "phantom_membrane", "prismarine_shard", "feather", "leather"};

    private static final String[] CROPS = {"wheat", "carrot", "potato", "beetroot", "melon_slice", "pumpkin",
            "cocoa_beans", "sugar_cane", "nether_wart"};
    private static final String[] BLOCKS = {"diamond", "emerald", "gold", "redstone", "lapis", "quartz",
            "iron", "copper", "netherite"};

    /** A result and how many items it takes from each of the nine slots. */
    public record Match(Item output, ResourceKey<Enchantment> enchantment, int[] counts) {
        public ItemStack result(RegistryAccess registries) {
            ItemStack stack = new ItemStack(output);
            if (enchantment != null) {
                stack.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), 1);
            }
            return stack;
        }
    }

    private record Recipe(Item output, int perSlot) {}

    private static final Map<Item, Recipe> RECIPES = new LinkedHashMap<>();

    public static void initialize() {
        for (String name : ORES) add(name, ORE_PER_SLOT);
        for (String name : DROPS) add(name, DROP_PER_SLOT);
        for (String name : CROPS) add(name, CROP_PER_SLOT);
        // Plain items rather than BlockItems, so they can't be placed
        for (String name : BLOCKS) {
            Item block = create("enchanted_" + name + "_block", Tier.EPIC);
            CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(tab -> tab.accept(block));
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(tab -> {
            for (Recipe recipe : RECIPES.values()) tab.accept(recipe.output());
        });
    }

    private static void add(String vanillaName, int perSlot) {
        Item input = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("minecraft", vanillaName));
        RECIPES.put(input, new Recipe(create("enchanted_" + vanillaName, Tier.RARE), perSlot));
    }

    private static Item create(String name, Tier tier) {
        Item item = ModItems.register(name, Item::new, new Item.Properties()
                .rarity(Rarity.UNCOMMON)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
        ModItems.tier(item, tier);
        return item;
    }

    private static Item mod(String name) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, name));
    }

    /** A recipe that may need several items in a slot. Cells read "item" or "item*count". */
    public record Stacked(String output, ResourceKey<Enchantment> enchantment, String[] cells) {}

    private static String[] cells(String... values) {
        return values;
    }

    public static List<Stacked> stacked() {
        List<Stacked> list = new ArrayList<>();
        String pearl4 = "hyperion:enchanted_ender_pearl*4";
        String string32 = "hyperion:enchanted_string*32";
        list.add(new Stacked("hyperion:render", null, cells(
                string32, "hyperion:enchanted_quartz_block", null,
                string32, "hyperion:alien_core", "hyperion:enchanted_ender_pearl*32",
                string32, "hyperion:enchanted_breeze_rod", null)));
        list.add(new Stacked("minecraft:enchanted_book", Enchants.REPLENISH, cells(
                null, "minecraft:paper", null,
                "minecraft:paper", "hyperion:enchanted_potato*16", "minecraft:paper",
                null, "minecraft:paper", null)));
        list.add(new Stacked("hyperion:everpearl", null, cells(
                pearl4, pearl4, pearl4, pearl4, "hyperion:everbone_marrow", pearl4, pearl4, pearl4, pearl4)));
        list.add(new Stacked("hyperion:infiquiver", null, cells(
                string32, string32, string32,
                "hyperion:handle_of_precision", "hyperion:everbone_marrow", "hyperion:handle_of_precision",
                string32, string32, string32)));
        for (int column = 0; column < 3; column++) {
            String[] sword = new String[9];
            sword[column] = sword[column + 3] = pearl4;
            sword[column + 6] = "hyperion:enchanted_diamond";
            list.add(new Stacked("hyperion:aspect_of_the_end", null, sword));
            String[] wand = new String[9];
            wand[column] = wand[column + 3] = "hyperion:enchanted_rotten_flesh*32";
            wand[column + 6] = "minecraft:stick";
            list.add(new Stacked("hyperion:rotten_wand", null, wand));
        }
        return list;
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    public static String itemId(String cell) {
        return cell.split("\\*")[0];
    }

    public static int count(String cell) {
        return cell.contains("*") ? Integer.parseInt(cell.split("\\*")[1]) : 1;
    }

    /** Returns the matching stacked recipe for a 3x3 grid, or null. */
    public static Match match(CraftingContainer grid) {
        if (grid.getWidth() != 3 || grid.getHeight() != 3) return null;

        // Enchanted materials: the first five slots
        Item first = grid.getItem(0).getItem();
        Recipe recipe = RECIPES.get(first);
        if (recipe != null) {
            Item[] items = new Item[9];
            int[] counts = new int[9];
            for (int slot = 0; slot < SLOTS; slot++) {
                items[slot] = first;
                counts[slot] = recipe.perSlot();
            }
            if (fits(grid, items, counts)) return new Match(recipe.output(), null, counts);
        }

        for (Stacked each : stacked()) {
            Item[] items = new Item[9];
            int[] counts = new int[9];
            for (int slot = 0; slot < 9; slot++) {
                if (each.cells()[slot] == null) continue;
                items[slot] = item(itemId(each.cells()[slot]));
                counts[slot] = count(each.cells()[slot]);
            }
            if (fits(grid, items, counts)) return new Match(item(each.output()), each.enchantment(), counts);
        }
        return null;
    }

    private static boolean fits(CraftingContainer grid, Item[] items, int[] counts) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = grid.getItem(slot);
            if (items[slot] == null) {
                if (!stack.isEmpty()) return false;
            } else if (!stack.is(items[slot]) || stack.getCount() < counts[slot]) {
                return false;
            }
        }
        return true;
    }
}
