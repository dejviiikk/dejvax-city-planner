package cz.dejvax.cityplanner.scan;

import java.util.Arrays;

/** Bounded flood fill, followed by stable region records. No recursive stack or monolithic pass. */
public final class RegionAnalyzer {
    private final Survey s;
    private final int[] queue;
    private int cursor, head, tail, id, minX, minZ, maxX, maxZ;
    private Category type;
    public RegionAnalyzer(Survey survey) {
        s = survey; queue = new int[s.bounds.size()]; Arrays.fill(s.regions, -1); s.objects.clear();
    }
    public boolean step() {
        if (head < tail) {
            int i = queue[head++], x = s.bounds.x(i), z = s.bounds.z(i), w = s.bounds.width();
            minX = Math.min(minX, x); maxX = Math.max(maxX, x); minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
            if (i % w > 0) add(i - 1);
            if (i % w < w - 1) add(i + 1);
            if (i >= w) add(i - w);
            if (i + w < queue.length) add(i + w);
            if (head == tail) {
                s.objects.add(new Survey.Region(id, type, tail, minX, minZ, maxX, maxZ)); id++;
            }
            return false;
        }
        if (cursor >= queue.length) return true;
        int i = cursor++;
        if (s.regions[i] >= 0 || s.category(i) == Category.UNKNOWN || s.category(i) == Category.EMPTY) return false;
        type = s.category(i); head = 0; tail = 0;
        minX = maxX = s.bounds.x(i); minZ = maxZ = s.bounds.z(i); add(i);
        return false;
    }
    private void add(int i) {
        if (s.regions[i] == -1 && s.category(i) == type) { s.regions[i] = id; queue[tail++] = i; }
    }
}
