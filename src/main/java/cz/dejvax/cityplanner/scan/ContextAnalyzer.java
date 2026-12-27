package cz.dejvax.cityplanner.scan;

/** Local context is deliberately conservative; every urban inference remains editable. */
final class ContextAnalyzer {
    private final Survey s;
    private final byte[] original;
    private int index;
    ContextAnalyzer(Survey survey) { s = survey; original = s.categories.clone(); }
    boolean step() {
        if (index >= original.length) return true;
        int i = index++, w = s.bounds.width(), x = i % w, z = i / w;
        Category type = Category.byId(original[i]);
        if (type != Category.ROAD && type != Category.LAND) return false;
        int paved = 0, valid = 0, marking = 0, sum = 0;
        for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
            int nx = x + dx, nz = z + dz;
            if (nx < 0 || nx >= w || nz < 0 || nz >= s.bounds.depth()) continue;
            int j = nz * w + nx;
            if (s.heights[j] == Short.MIN_VALUE) continue;
            valid++; sum += s.heights[j];
            if (original[j] == Category.ROAD.ordinal() && Math.abs(s.heights[j] - s.heights[i]) <= 1) paved++;
            if (s.surface[j].equals("minecraft:white_concrete") || s.surface[j].equals("minecraft:yellow_concrete")) marking++;
        }
        if (type == Category.ROAD) {
            if (paved >= 30 && marking >= 2) { s.categories[i] = (byte)Category.PARKING.ordinal(); s.confidence[i] = 50; }
            else if (paved >= 8) s.confidence[i] = (byte)Math.max(s.confidence[i], 55);
        } else if (valid >= 20) {
            double delta = s.heights[i] - (double)sum / valid;
            if (Math.abs(delta) >= 2) {
                s.categories[i] = (byte)(delta > 0 ? Category.HILL : Category.VALLEY).ordinal(); s.confidence[i] = 45;
            }
        }
        return false;
    }
}
