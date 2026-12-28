package cz.dejvax.cityplanner.scan;

import java.util.Set;

public final class Classifier {
    private Classifier() {}
    private static final class DefaultPalette { static final BlockPalette VALUE=BlockPalette.defaults(); }
    public record Guess(Category category, int confidence) {}
    private static final Set<String> ROAD = Set.of("minecraft:black_concrete", "minecraft:gray_concrete", "minecraft:gray_concrete_powder", "minecraft:black_terracotta");
    private static final Set<String> SIGN_NAMESPACES = Set.of("roadsigns", "road_signs", "roadstuff");
    // Registry names checked against Saro's Road Signs Fabric 26.3, version 4.22.
    private static final Set<String> SARO_SIGNS = Set.of("custom_sign_shape", "fahrradv", "feuerlo", "flugzeutwarn", "fussverbot",
            "gradlinks", "gradrechts", "kamping", "kh", "links_kurv", "linkskurveschwer", "new_traffic_light",
            "rechtskurv", "rechtskurveschwer", "rechtslinks", "resturant", "see", "spiel", "spiele", "stadtausgang",
            "stadteingang", "taxi", "vor_fahrt", "warn_barke_ohne_licht", "warn_schild", "wendenv", "wind", "zebra");
    public static Guess classify(BlockSample top, boolean sign, boolean built, boolean farm) {
        return classify(top,sign,built,farm,DefaultPalette.VALUE);
    }
    public static Guess classify(BlockSample top,boolean sign,boolean built,boolean farm,BlockPalette palette){
        String id = top.id();
        if (sign) return new Guess(Category.SIGN, 90);
        if (top.air()) return new Guess(Category.EMPTY, 100);
        if (fence(id)) return new Guess(Category.FENCE, 85);
        Category explicit=palette.explicit(id);if(explicit!=null)return new Guess(explicit,95);
        if (top.water()) return new Guess(Category.WATER, 98);
        if (top.leaves() || top.log()) return new Guess(Category.FOREST, 95);
        if (farm || top.crop() || id.equals("minecraft:farmland")) return new Guess(Category.FARMLAND, 95);
        if (id.startsWith("saros_road_signs_mod:asphalt")) return new Guess(Category.ROAD, 90);
        if (id.equals("saros_road_signs_mod:gehweg")) return new Guess(Category.SIDEWALK, 90);
        if (ROAD.contains(id) && !built) return new Guess(Category.ROAD, 35);
        if (id.contains("stone") && (id.endsWith("_slab") || id.endsWith("_stairs")) && !built)
            return new Guess(Category.SIDEWALK, 40);
        if (id.equals("minecraft:grass_block") || id.equals("minecraft:dirt") || id.equals("minecraft:sand") || id.equals("minecraft:gravel"))
            return new Guess(Category.LAND, 40);
        if (built) return new Guess(Category.BUILDING, 65);
        return new Guess(Category.OTHER, 20);
    }
    public static boolean sign(String id) {
        if (id.startsWith("saros_road_signs_mod:")) {
            String path = id.substring("saros_road_signs_mod:".length());
            return path.startsWith("schild") || path.startsWith("schlid") || path.startsWith("schilf_") || path.startsWith("schuld_")
                    || path.startsWith("trafficlight") || path.equals("stopp_schild") || path.equals("kreisverkehr_schild") || SARO_SIGNS.contains(path);
        }
        String namespace = id.substring(0, id.indexOf(':') < 0 ? 0 : id.indexOf(':'));
        return SIGN_NAMESPACES.contains(namespace) && (id.contains("sign") || id.contains("traffic"));
    }
    public static boolean construction(String id) {
        return id.contains("glass") || id.contains("bricks") || id.endsWith("_planks") || id.endsWith("_door");
    }
    public static boolean fence(String id) {
        return id.endsWith("_fence") || id.endsWith("_fence_gate") || id.endsWith("_wall") || id.equals("minecraft:iron_bars");
    }
    public static boolean marking(String id) {
        return id.equals("minecraft:white_concrete") || id.equals("minecraft:yellow_concrete")
                || id.contains(":white_marking_") || id.contains(":yellow_marking_");
    }
}
