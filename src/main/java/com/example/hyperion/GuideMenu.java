package com.example.hyperion;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Three pages: groups, the items in a group, and one item's recipe or source. */
public class GuideMenu extends ChestMenu {
    private record Entry(String category, String output, String[] grid, String note) {}

    private static final String[][] CATEGORIES = {
            {"Enchanted items", "hyperion:enchanted_diamond"},
            {"Enchanted blocks", "hyperion:enchanted_diamond_block"},
            {"Weapons and tools", "hyperion:hyperion"},
            {"Special items", "hyperion:slayer_codex"},
            {"Enchantment books", "minecraft:enchanted_book"},
            {"Drops", "hyperion:necrons_handle"},
            {"Runes", "minecraft:amethyst_shard"}
    };
    private static final int BACK = 45;

    private final Container icons;
    private String category;
    private Entry entry;
    private final Player viewer;

    public GuideMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(54));
    }

    private GuideMenu(int id, Inventory inventory, Container icons) {
        super(MenuType.GENERIC_9x6, id, inventory, icons, 6);
        this.icons = icons;
        this.viewer = inventory.player;
        draw();
    }

    // Built when needed, so every item is registered by then
    private static List<Entry> entries() {
        return List.of(
            new Entry("Enchanted items", "hyperion:enchanted_coal", new String[] {"minecraft:coal*5", "minecraft:coal*5", "minecraft:coal*5", "minecraft:coal*5", "minecraft:coal*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_iron_ingot", new String[] {"minecraft:iron_ingot*5", "minecraft:iron_ingot*5", "minecraft:iron_ingot*5", "minecraft:iron_ingot*5", "minecraft:iron_ingot*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_copper_ingot", new String[] {"minecraft:copper_ingot*5", "minecraft:copper_ingot*5", "minecraft:copper_ingot*5", "minecraft:copper_ingot*5", "minecraft:copper_ingot*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_gold_ingot", new String[] {"minecraft:gold_ingot*5", "minecraft:gold_ingot*5", "minecraft:gold_ingot*5", "minecraft:gold_ingot*5", "minecraft:gold_ingot*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_redstone", new String[] {"minecraft:redstone*5", "minecraft:redstone*5", "minecraft:redstone*5", "minecraft:redstone*5", "minecraft:redstone*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_lapis_lazuli", new String[] {"minecraft:lapis_lazuli*5", "minecraft:lapis_lazuli*5", "minecraft:lapis_lazuli*5", "minecraft:lapis_lazuli*5", "minecraft:lapis_lazuli*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_diamond", new String[] {"minecraft:diamond*5", "minecraft:diamond*5", "minecraft:diamond*5", "minecraft:diamond*5", "minecraft:diamond*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_emerald", new String[] {"minecraft:emerald*5", "minecraft:emerald*5", "minecraft:emerald*5", "minecraft:emerald*5", "minecraft:emerald*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_quartz", new String[] {"minecraft:quartz*5", "minecraft:quartz*5", "minecraft:quartz*5", "minecraft:quartz*5", "minecraft:quartz*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_netherite_scrap", new String[] {"minecraft:netherite_scrap*5", "minecraft:netherite_scrap*5", "minecraft:netherite_scrap*5", "minecraft:netherite_scrap*5", "minecraft:netherite_scrap*5", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_bone", new String[] {"minecraft:bone*10", "minecraft:bone*10", "minecraft:bone*10", "minecraft:bone*10", "minecraft:bone*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_rotten_flesh", new String[] {"minecraft:rotten_flesh*10", "minecraft:rotten_flesh*10", "minecraft:rotten_flesh*10", "minecraft:rotten_flesh*10", "minecraft:rotten_flesh*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_ender_pearl", new String[] {"minecraft:ender_pearl*10", "minecraft:ender_pearl*10", "minecraft:ender_pearl*10", "minecraft:ender_pearl*10", "minecraft:ender_pearl*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_string", new String[] {"minecraft:string*10", "minecraft:string*10", "minecraft:string*10", "minecraft:string*10", "minecraft:string*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_spider_eye", new String[] {"minecraft:spider_eye*10", "minecraft:spider_eye*10", "minecraft:spider_eye*10", "minecraft:spider_eye*10", "minecraft:spider_eye*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_gunpowder", new String[] {"minecraft:gunpowder*10", "minecraft:gunpowder*10", "minecraft:gunpowder*10", "minecraft:gunpowder*10", "minecraft:gunpowder*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_slime_ball", new String[] {"minecraft:slime_ball*10", "minecraft:slime_ball*10", "minecraft:slime_ball*10", "minecraft:slime_ball*10", "minecraft:slime_ball*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_magma_cream", new String[] {"minecraft:magma_cream*10", "minecraft:magma_cream*10", "minecraft:magma_cream*10", "minecraft:magma_cream*10", "minecraft:magma_cream*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_blaze_rod", new String[] {"minecraft:blaze_rod*10", "minecraft:blaze_rod*10", "minecraft:blaze_rod*10", "minecraft:blaze_rod*10", "minecraft:blaze_rod*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_breeze_rod", new String[] {"minecraft:breeze_rod*10", "minecraft:breeze_rod*10", "minecraft:breeze_rod*10", "minecraft:breeze_rod*10", "minecraft:breeze_rod*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_ghast_tear", new String[] {"minecraft:ghast_tear*10", "minecraft:ghast_tear*10", "minecraft:ghast_tear*10", "minecraft:ghast_tear*10", "minecraft:ghast_tear*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_phantom_membrane", new String[] {"minecraft:phantom_membrane*10", "minecraft:phantom_membrane*10", "minecraft:phantom_membrane*10", "minecraft:phantom_membrane*10", "minecraft:phantom_membrane*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_prismarine_shard", new String[] {"minecraft:prismarine_shard*10", "minecraft:prismarine_shard*10", "minecraft:prismarine_shard*10", "minecraft:prismarine_shard*10", "minecraft:prismarine_shard*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_feather", new String[] {"minecraft:feather*10", "minecraft:feather*10", "minecraft:feather*10", "minecraft:feather*10", "minecraft:feather*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_leather", new String[] {"minecraft:leather*10", "minecraft:leather*10", "minecraft:leather*10", "minecraft:leather*10", "minecraft:leather*10", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_wheat", new String[] {"minecraft:wheat*15", "minecraft:wheat*15", "minecraft:wheat*15", "minecraft:wheat*15", "minecraft:wheat*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_carrot", new String[] {"minecraft:carrot*15", "minecraft:carrot*15", "minecraft:carrot*15", "minecraft:carrot*15", "minecraft:carrot*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_potato", new String[] {"minecraft:potato*15", "minecraft:potato*15", "minecraft:potato*15", "minecraft:potato*15", "minecraft:potato*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_beetroot", new String[] {"minecraft:beetroot*15", "minecraft:beetroot*15", "minecraft:beetroot*15", "minecraft:beetroot*15", "minecraft:beetroot*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_melon_slice", new String[] {"minecraft:melon_slice*15", "minecraft:melon_slice*15", "minecraft:melon_slice*15", "minecraft:melon_slice*15", "minecraft:melon_slice*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_pumpkin", new String[] {"minecraft:pumpkin*15", "minecraft:pumpkin*15", "minecraft:pumpkin*15", "minecraft:pumpkin*15", "minecraft:pumpkin*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_cocoa_beans", new String[] {"minecraft:cocoa_beans*15", "minecraft:cocoa_beans*15", "minecraft:cocoa_beans*15", "minecraft:cocoa_beans*15", "minecraft:cocoa_beans*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_sugar_cane", new String[] {"minecraft:sugar_cane*15", "minecraft:sugar_cane*15", "minecraft:sugar_cane*15", "minecraft:sugar_cane*15", "minecraft:sugar_cane*15", null, null, null, null}, null),
            new Entry("Enchanted items", "hyperion:enchanted_nether_wart", new String[] {"minecraft:nether_wart*15", "minecraft:nether_wart*15", "minecraft:nether_wart*15", "minecraft:nether_wart*15", "minecraft:nether_wart*15", null, null, null, null}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_diamond_block", new String[] {"hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond", "hyperion:enchanted_diamond"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_emerald_block", new String[] {"hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald", "hyperion:enchanted_emerald"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_gold_block", new String[] {"hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot", "hyperion:enchanted_gold_ingot"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_redstone_block", new String[] {"hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone", "hyperion:enchanted_redstone"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_lapis_block", new String[] {"hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli", "hyperion:enchanted_lapis_lazuli"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_quartz_block", new String[] {"hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz", "hyperion:enchanted_quartz"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_iron_block", new String[] {"hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot", "hyperion:enchanted_iron_ingot"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_copper_block", new String[] {"hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot", "hyperion:enchanted_copper_ingot"}, null),
            new Entry("Enchanted blocks", "hyperion:enchanted_netherite_block", new String[] {"hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap", "hyperion:enchanted_netherite_scrap"}, null),
            new Entry("Weapons and tools", "hyperion:unrefined_wither_blade", new String[] {null, "minecraft:nether_star", null, null, "hyperion:enchanted_netherite_block", null, null, "hyperion:necrons_handle", null}, null),
            new Entry("Weapons and tools", "hyperion:hyperion", new String[] {"minecraft:wither_skeleton_skull", "hyperion:enchanted_blaze_rod", "minecraft:wither_skeleton_skull", "hyperion:enchanted_blaze_rod", "hyperion:unrefined_wither_blade", "hyperion:enchanted_blaze_rod", "minecraft:wither_skeleton_skull", null, "minecraft:wither_skeleton_skull"}, null),
            new Entry("Weapons and tools", "hyperion:aspect_of_the_end", new String[] {null, "hyperion:enchanted_ender_pearl*4", null, null, "hyperion:enchanted_ender_pearl*4", null, null, "hyperion:enchanted_diamond", null}, null),
            new Entry("Weapons and tools", "hyperion:render", new String[] {"hyperion:enchanted_string*32", "hyperion:enchanted_quartz_block", null, "hyperion:enchanted_string*32", "hyperion:alien_core", "hyperion:enchanted_ender_pearl*32", "hyperion:enchanted_string*32", "hyperion:enchanted_breeze_rod", null}, null),
            new Entry("Weapons and tools", "hyperion:rotten_wand", new String[] {null, "hyperion:enchanted_rotten_flesh*32", null, null, "hyperion:enchanted_rotten_flesh*32", null, null, "minecraft:stick", null}, "Needs Zombie Slayer level 4"),
            new Entry("Weapons and tools", "hyperion:infiquiver", new String[] {"hyperion:enchanted_string*32", "hyperion:enchanted_string*32", "hyperion:enchanted_string*32", "hyperion:handle_of_precision", "hyperion:everbone_marrow", "hyperion:handle_of_precision", "hyperion:enchanted_string*32", "hyperion:enchanted_string*32", "hyperion:enchanted_string*32"}, null),
            new Entry("Special items", "hyperion:slayer_codex", new String[] {"hyperion:enchanted_sugar_cane", "minecraft:ender_pearl", "hyperion:enchanted_sugar_cane", "minecraft:bone", "hyperion:enchanted_redstone", "minecraft:rotten_flesh", "hyperion:enchanted_sugar_cane", "minecraft:spider_eye", "hyperion:enchanted_sugar_cane"}, null),
            new Entry("Enchantment books", "hyperion:energizer_x_book", null, "Obtaining comes in a later patch"),
            new Entry("Special items", "hyperion:everpearl", new String[] {"hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4", "hyperion:everbone_marrow", "hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4", "hyperion:enchanted_ender_pearl*4"}, null),
            new Entry("Special items", "hyperion:crafting_guide", new String[] {"minecraft:book", "minecraft:crafting_table", null, null, null, null, null, null, null}, "Any arrangement"),
            new Entry("Enchantment books", "minecraft:enchanted_book|Replenish", new String[] {null, "minecraft:paper", null, "minecraft:paper", "hyperion:enchanted_potato*16", "minecraft:paper", null, "minecraft:paper", null}, null),
            new Entry("Enchantment books", "minecraft:enchanted_book|Smelting Touch", null, "Enchanting table, low levels"),
            new Entry("Enchantment books", "minecraft:enchanted_book|Lifesteal", null, "Enchanting table (rare) or librarian level 1 trade"),
            new Entry("Enchantment books", "minecraft:enchanted_book|Energizer", null, "8% from ominous vaults"),
            new Entry("Enchantment books", "minecraft:enchanted_book|Harvesting", null, "Farmer level 1 trade"),
            new Entry("Drops", "hyperion:necrons_handle", null, "Kill the Ender Dragon"),
            new Entry("Drops", "hyperion:implosion_scroll", null, "10% when you kill a Wither"),
            new Entry("Drops", "hyperion:wither_shield_scroll", null, "1.5% per End City chest"),
            new Entry("Drops", "hyperion:shadow_warp_scroll", null, "2.5% per Ancient City chest"),
            new Entry("Drops", "hyperion:handle_of_precision", null, "3% from Tier 3 and 4 Skeleton slayer bosses"),
            new Entry("Drops", "hyperion:wretched_brain", null, "1% from the Tier 4 Zombie slayer boss"),
            new Entry("Drops", "hyperion:primordial_eye", null, "1% from the Tier 4 Spider slayer boss"),
            new Entry("Drops", "hyperion:everbone_marrow", null, "1% from the Tier 4 Skeleton slayer boss"),
            new Entry("Drops", "hyperion:alien_core", null, "1% from the Tier 4 Enderman slayer boss"),
            new Entry("Drops", "hyperion:the_inferno", null, "1% from the Tier 4 Blaze slayer boss"),
            new Entry("Drops", "hyperion:divine_carrot", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_wheat", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_melon", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_cocoa_bean", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_pumpkin", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_beetroot", null, "1 in 100,000 when you break this crop"),
            new Entry("Drops", "hyperion:divine_potato", null, "1 in 100,000 when you break this crop"));
    }

    private static ItemStack named(ItemStack stack, String name, ChatFormatting color) {
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(name).withStyle(style -> style.withColor(color).withItalic(false)));
        return stack;
    }

    /** Outputs written as "item|Name" get their own name, for enchantment books. */
    private static ItemStack output(Entry entry) {
        String[] parts = entry.output().split("\\|");
        ItemStack stack = new ItemStack(Enchanted.item(parts[0]));
        return parts.length > 1 ? named(stack, parts[1] + " book", ChatFormatting.AQUA) : stack;
    }

    private List<Entry> inCategory() {
        if (category.equals("Runes")) return runes();
        return entries().stream().filter(each -> each.category().equals(category)).toList();
    }

    private static net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag(String name) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, name));
    }

    /** Filled by the Skynilla Runes add-on. Notes starting with @ are translation keys. */
    private List<Entry> runes() {
        List<Entry> list = new java.util.ArrayList<>();
        for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag("guide_runes"))) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(holder.value());
            boolean hidden = holder.is(tag("guide_secret")) && !Discoveries.has(viewer, id.toString());
            list.add(new Entry("Runes", id.toString(), null,
                    hidden ? "???" : "@guide." + id.getNamespace() + "." + id.getPath()));
        }
        return list;
    }

    private void draw() {
        icons.clearContent();
        if (category == null) {
            for (int k = 0; k < CATEGORIES.length; k++) {
                icons.setItem(11 + k % 3 + 9 * (k / 3) * 2 + k % 3,
                        named(new ItemStack(Enchanted.item(CATEGORIES[k][1])), CATEGORIES[k][0], ChatFormatting.GOLD));
            }
            return;
        }
        icons.setItem(BACK, named(new ItemStack(Enchanted.item("minecraft:arrow")), "Back", ChatFormatting.WHITE));
        if (entry == null) {
            List<Entry> list = inCategory();
            for (int k = 0; k < list.size() && k < BACK; k++) icons.setItem(k, output(list.get(k)));
            return;
        }
        if (entry.grid() != null) {
            for (int cell = 0; cell < 9; cell++) {
                if (entry.grid()[cell] == null) continue;
                ItemStack stack = new ItemStack(Enchanted.item(Enchanted.itemId(entry.grid()[cell])));
                stack.setCount(Enchanted.count(entry.grid()[cell]));
                icons.setItem(10 + cell % 3 + 9 * (cell / 3), stack);
            }
            icons.setItem(23, named(new ItemStack(Enchanted.item("minecraft:crafting_table")),
                    "Crafting table", ChatFormatting.GRAY));
            icons.setItem(25, output(entry));
        } else {
            icons.setItem(13, output(entry));
        }
        if (entry.note() != null) {
            ItemStack info = named(new ItemStack(Enchanted.item("minecraft:paper")),
                    "How to get it", ChatFormatting.YELLOW);
            info.set(DataComponents.LORE, new ItemLore(List.of((entry.note().startsWith("@")
                    ? Component.translatable(entry.note().substring(1)) : Component.literal(entry.note()))
                    .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))));
            icons.setItem(entry.grid() == null ? 22 : 40, info);
        }
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot >= 0 && slot < 54 && !icons.getItem(slot).isEmpty()) {
            if (category == null) {
                for (int k = 0; k < CATEGORIES.length; k++) {
                    if (slot == 11 + k % 3 + 9 * (k / 3) * 2 + k % 3) category = CATEGORIES[k][0];
                }
            } else if (slot == BACK) {
                if (entry != null) entry = null;
                else category = null;
            } else if (entry == null && slot < inCategory().size()) {
                entry = inCategory().get(slot);
            }
            draw();
        }
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
