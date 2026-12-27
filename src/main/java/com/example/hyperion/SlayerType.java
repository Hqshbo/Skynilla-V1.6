package com.example.hyperion;

/** The five slayers. Health and damage are in hearts, one entry per tier. */
public enum SlayerType {
    ZOMBIE("Zombie", "zombie", "zombie_head", new int[] {50, 75, 125, 200}, new float[] {3, 5, 6.5f, 8.5f},
            "wretched_brain", new String[][] {{"rotten_flesh:5"}, {"rotten_flesh:10"}, {"rotten_flesh:20"},
                    {"hyperion:enchanted_rotten_flesh:1"}}, "zombie", "husk", "drowned", "zombie_villager"),
    SPIDER("Spider", "spider", "spider_eye", new int[] {60, 85, 140, 220}, new float[] {4, 6, 7.5f, 9},
            "primordial_eye", new String[][] {{"string:5"}, {"string:10", "spider_eye:3"},
                    {"string:20", "spider_eye:6"}, {"string:30", "spider_eye:10"}}, "spider", "cave_spider"),
    SKELETON("Skeleton", "skeleton", "skeleton_skull", new int[] {40, 70, 100, 150}, new float[] {3.5f, 5, 7, 8.5f},
            "everbone_marrow", new String[][] {{"bone:5"}, {"bone:10"}, {"bone:20"},
                    {"hyperion:enchanted_bone:1"}}, "skeleton", "stray", "bogged", "parched"),
    ENDERMAN("Enderman", "enderman", "ender_pearl", new int[] {60, 100, 200, 350}, new float[] {3, 4, 6, 7.5f},
            "alien_core", new String[][] {{"ender_pearl:5"}, {"ender_pearl:10"}, {"ender_pearl:20"},
                    {"hyperion:enchanted_ender_pearl:1"}}, "enderman"),
    BLAZE("Blaze", "blaze", "blaze_powder", new int[] {70, 125, 250, 400}, new float[] {4.5f, 6, 7.5f, 9.5f},
            "the_inferno", new String[][] {{"blaze_rod:5"}, {"blaze_rod:10"}, {"blaze_rod:20"},
                    {"hyperion:enchanted_blaze_rod:1"}}, "blaze");

    public String bossName() {
        return switch (this) {
            case ZOMBIE -> "Livid Ghoul";
            case SPIDER -> "Arachnid Queen";
            case SKELETON -> "Undying Archer";
            case ENDERMAN -> "Nullscape Headhunter";
            case BLAZE -> "Inferno Demonlord";
        };
    }

    public String[] abilities(int tier) {
        return switch (this) {
            case ZOMBIE -> tier == 4 ? new String[] {"Enrager", "Arise!"} : tier == 3 ? new String[] {"Enrager"}
                    : new String[0];
            case SPIDER -> tier >= 3 ? new String[] {"Web Shooter", "Lunge", "Hold Still"}
                    : tier == 2 ? new String[] {"Web Shooter", "Lunge"} : new String[] {"Web Shooter"};
            case SKELETON -> tier == 4 ? new String[] {"Missed Me!", "Sentry Turret", "Return At Once!"}
                    : tier == 3 ? new String[] {"Missed Me!", "Sentry Turret"}
                    : new String[] {"Missed Me!"};
            case ENDERMAN -> tier == 4 ? new String[] {"Hit Shield", "Soul Squeeze", "Outburst", "Yang Glyph"}
                    : tier >= 2 ? new String[] {"Hit Shield", "Soul Squeeze"} : new String[] {"Hit Shield"};
            case BLAZE -> tier == 4 ? new String[] {"Armored Behemoth", "Maelstrom", "Pyromaniac", "For the Demonlord!"}
                    : tier == 3 ? new String[] {"Armored Behemoth", "Maelstrom", "Pyromaniac"}
                    : tier == 2 ? new String[] {"Armored Behemoth", "Maelstrom"} : new String[] {"Armored Behemoth"};
        };
    }

    public final String title;
    public final String entity;
    public final String icon;
    public final int[] hearts;
    public final float[] damage;
    public final String rareDrop;
    public final String[][] drops;
    public final java.util.List<String> countedMobs;

    SlayerType(String title, String entity, String icon, int[] hearts, float[] damage, String rareDrop,
               String[][] drops, String... countedMobs) {
        this.title = title;
        this.entity = entity;
        this.icon = icon;
        this.hearts = hearts;
        this.damage = damage;
        this.rareDrop = rareDrop;
        this.drops = drops;
        this.countedMobs = java.util.List.of(countedMobs);
    }
}
