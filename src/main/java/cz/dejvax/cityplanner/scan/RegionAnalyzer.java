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
            if (i % w > 0) add(i - 1,i);
            if (i % w < w - 1) add(i + 1,i);
            if (i >= w) add(i - w,i);
            if (i + w < queue.length) add(i + w,i);
            if (head == tail) {
                int minimum = type == Category.SIGN ? 1 : type == Category.BUILDING ? 9 : type == Category.LAND ? 16 : 4;
                if (tail >= minimum) {
                    s.objects.add(new Survey.Region(id, type, tail, minX, minZ, maxX, maxZ)); id++;
                } else {
                    // Retain sampled layers and single-cell corrections without counting noise as objects.
                    for(int k=0;k<tail;k++)s.regions[queue[k]]=-2;
                }
            }
            return false;
        }
        if (cursor >= queue.length) return true;
        int i = cursor++;
        if (s.regions[i] != -1 || s.category(i) == Category.UNKNOWN || s.category(i) == Category.EMPTY) return false;
        type = s.category(i); head = 0; tail = 0;
        minX = maxX = s.bounds.x(i); minZ = maxZ = s.bounds.z(i); add(i,i);
        return false;
    }
    private void add(int i,int from) {
        if((type==Category.ROAD||type==Category.SIDEWALK||type==Category.PARKING||type==Category.DRIVEWAY)
                &&s.heights[i]!=Short.MIN_VALUE&&s.heights[from]!=Short.MIN_VALUE&&Math.abs(s.heights[i]-s.heights[from])>1)return;
        if (s.regions[i] == -1 && s.category(i) == type) { s.regions[i] = id; queue[tail++] = i; }
    }
}
