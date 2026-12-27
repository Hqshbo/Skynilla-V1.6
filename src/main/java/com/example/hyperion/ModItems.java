package com.example.hyperion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;

public class ModItems {
    // Must stay above the item fields, which add to it
    public static final Map<Item, Tier> TIERS = new HashMap<>();
    private static final List<Item> EXTRAS = new ArrayList<>();

    public static final Item UNREFINED_WITHER_BLADE = register("unrefined_wither_blade", Item::new,
            new Item.Properties().sword(ToolMaterial.DIAMOND, 3f, -2.4f).fireResistant().rarity(Rarity.RARE));

    public static final Item HYPERION = register("hyperion", HyperionItem::new,
            new Item.Properties().sword(ToolMaterial.NETHERITE, 4f, -2.4f).fireResistant().rarity(Rarity.EPIC));

    public static final Item IMPLOSION_SCROLL = scroll("implosion_scroll", "Implosion",
            text("Deals ", ChatFormatting.GRAY).append(text("5 hearts", ChatFormatting.RED))
                    .append(text(" of damage to nearby", ChatFormatting.GRAY)),
            text("mobs in a 5 block radius.", ChatFormatting.GRAY));
    public static final Item WITHER_SHIELD_SCROLL = scroll("wither_shield_scroll", "Wither Shield",
            text("Reduces damage taken for ", ChatFormatting.GRAY).append(text("5 seconds", ChatFormatting.GREEN)),
            text("and grants an ", ChatFormatting.GRAY).append(text("Absorption", ChatFormatting.GOLD))
                    .append(text(" shield.", ChatFormatting.GRAY)));
    public static final Item SHADOW_WARP_SCROLL = scroll("shadow_warp_scroll", "Shadow Warp",
            text("Warps you up to ", ChatFormatting.GRAY).append(text("8 blocks", ChatFormatting.GREEN)),
            text("ahead of where you look.", ChatFormatting.GRAY));

    public static final Item NECRONS_HANDLE = extra("necrons_handle", Tier.LEGENDARY);
    public static final Item ASPECT_OF_THE_END = keep(register("aspect_of_the_end", AspectOfTheEndItem::new,
            new Item.Properties().sword(ToolMaterial.DIAMOND, 3f, -2.4f).rarity(Rarity.RARE)), Tier.EPIC);

    public static final Item SLAYER_CODEX = keep(register("slayer_codex", SlayerCodexItem::new,
            new Item.Properties().stacksTo(1)), Tier.EPIC);

    public static final Item RENDER = keep(register("render", RenderBowItem::new,
            new Item.Properties().stacksTo(1).fireResistant().enchantable(1)
                    .component(DataComponents.LORE, renderLore())),
            Tier.MYTHIC);

    public static final Item HANDLE_OF_PRECISION = extra("handle_of_precision", Tier.LEGENDARY);
    public static final Item EVERPEARL = keep(register("everpearl", EverpearlItem::new,
            new Item.Properties().stacksTo(1).fireResistant()), Tier.EPIC);
    public static final Item ENERGIZER_X_BOOK = keep(register("energizer_x_book", Item::new,
            new Item.Properties().stacksTo(1).fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponents.LORE, new ItemLore(List.of(
                            text("Energizer-X", ChatFormatting.AQUA),
                            text("Removes every cooldown from the item.", ChatFormatting.GRAY),
                            text("Aspect of the End: infinite charges.", ChatFormatting.GRAY),
                            text("Combine in an anvil (30 levels).", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            text("[DIVINE ENCHANT]", ChatFormatting.AQUA).withStyle(ChatFormatting.BOLD))))),
            Tier.DIVINE);
    public static final TagKey<Item> ABILITY_WEAPONS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, "ability_weapons"));
    public static final Item INFIQUIVER = keep(register("infiquiver", InfiQuiverItem::new,
            new Item.Properties().stacksTo(1).fireResistant()), Tier.LEGENDARY);
    public static final Item ROTTEN_WAND = keep(register("rotten_wand", RottenWandItem::new,
            new Item.Properties().stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(
                    text("Ability: Rotten Odor ", ChatFormatting.GOLD)
                            .append(text("RIGHT CLICK", ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD)),
                    text("An 8x8 cloud slows mobs by 20%", ChatFormatting.GRAY),
                    text("0.5 damage per second, healing you 0.25.", ChatFormatting.GRAY),
                    text("Lasts 5 seconds.", ChatFormatting.DARK_GRAY),
                    Component.empty(),
                    text("EPIC WAND", ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD))))), Tier.EPIC);
    public static final Item CRAFTING_GUIDE = keep(register("crafting_guide", CraftingGuideItem::new,
            new Item.Properties().stacksTo(1)), Tier.RARE);

    private static ItemLore renderLore() {
        return new ItemLore(List.of(
                text("Damage: ", ChatFormatting.GRAY).append(text("+4 per arrow", ChatFormatting.RED)),
                Component.empty(),
                text("Ability: Triple Shot ", ChatFormatting.GOLD)
                        .append(text("LEFT CLICK", ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD)),
                text("Fires three arrows at once.", ChatFormatting.GRAY),
                text("Cooldown: ", ChatFormatting.DARK_GRAY).append(text("0.05s", ChatFormatting.GREEN)),
                Component.empty(),
                text("Ability: Ricochet ", ChatFormatting.GOLD)
                        .append(text("CHARGE SHOT", ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD)),
                text("The arrow bounces to hit twice more.", ChatFormatting.GRAY),
                text("First bounce ", ChatFormatting.GRAY).append(text("stuns", ChatFormatting.YELLOW))
                        .append(text(" for 0.15s.", ChatFormatting.GRAY)),
                text("Second bounce: ", ChatFormatting.GRAY).append(text("1.15x damage", ChatFormatting.RED))
                        .append(text(" taken for 5s.", ChatFormatting.GRAY)),
                Component.empty(),
                text("MYTHIC BOW", ChatFormatting.LIGHT_PURPLE).withStyle(ChatFormatting.BOLD)));
    }

    static {
        tier(UNREFINED_WITHER_BLADE, Tier.EPIC);
        tier(HYPERION, Tier.LEGENDARY);
        tier(IMPLOSION_SCROLL, Tier.EPIC);
        tier(WITHER_SHIELD_SCROLL, Tier.EPIC);
        tier(SHADOW_WARP_SCROLL, Tier.EPIC);
        // These drop from the Tier 4 slayer bosses once slayers are added
        for (String name : new String[] {"wretched_brain", "primordial_eye", "everbone_marrow", "alien_core", "the_inferno"}) {
            extra(name, Tier.LEGENDARY);
        }
        for (String crop : DivineCrops.NAMES) extra("divine_" + crop, Tier.DIVINE);
    }

    static void tier(Item item, Tier tier) {
        TIERS.put(item, tier);
    }

    private static Item keep(Item item, Tier tier) {
        tier(item, tier);
        EXTRAS.add(item);
        return item;
    }

    private static Item extra(String name, Tier tier) {
        return keep(register(name, Item::new, new Item.Properties().fireResistant()), tier);
    }

    private static MutableComponent text(String value, ChatFormatting color) {
        return Component.literal(value).withStyle(style -> style.withColor(color).withItalic(false));
    }

    // SkyBlock-style tooltip. Scrolls are Epic there, which is dark purple
    private static Item scroll(String name, String ability, Component first, Component second) {
        List<Component> lore = List.of(
                text("Combinable in Anvil", ChatFormatting.GRAY),
                text("Applies the " + ability + " ability when", ChatFormatting.GRAY),
                text("combined with a Hyperion.", ChatFormatting.GRAY),
                Component.empty(),
                text("Ability: " + ability + " ", ChatFormatting.GOLD)
                        .append(text("RIGHT CLICK", ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD)),
                first,
                second,
                Component.empty(),
                text("EPIC ABILITY SCROLL", ChatFormatting.DARK_PURPLE).withStyle(ChatFormatting.BOLD));
        return register(name, Item::new, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)
                .component(DataComponents.LORE, new ItemLore(lore)));
    }

    static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(HyperionMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> {
            EXTRAS.forEach(tab::accept);
            tab.accept(UNREFINED_WITHER_BLADE);
            tab.accept(HYPERION);
            tab.accept(IMPLOSION_SCROLL);
            tab.accept(WITHER_SHIELD_SCROLL);
            tab.accept(SHADOW_WARP_SCROLL);
        });
    }
}
