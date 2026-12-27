package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.planning.RoadPlan;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Pure client graphics. No particles, temporary blocks or server packets. */
public final class RoadPreview {
    private record Frame(RoadPlan plan, int selected, boolean visible) {}
    private static volatile Frame frame = new Frame(null, -1, false);
    public static volatile int lastRenderedSegments;
    private RoadPreview() {}
    public static void publish(RoadPlan plan, int selected, boolean visible) { frame = new Frame(plan, selected, visible); }
    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Frame current = frame; lastRenderedSegments = 0;
            if (!current.visible || current.plan == null) return;
            try (var collector = context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
                for (int v = 0; v < current.plan.variants().size(); v++) {
                    if (current.selected >= 0 && current.selected != v) continue;
                    var variant = current.plan.variants().get(v); if (!variant.found()) continue;
                    List<RoadPlan.Point> points = variant.points();
                    double offset = 0.1 + v * 0.07, radius = current.plan.settings().width() / 2.0;
                    for (int i = 1; i < points.size() && lastRenderedSegments < 6000; i++) {
                        var a = points.get(i-1); var b = points.get(i);
                        Vec3 start = new Vec3(a.x()+0.5, a.y()+offset, a.z()+0.5), end = new Vec3(b.x()+0.5, b.y()+offset, b.z()+0.5);
                        if (start.distanceToSqr(context.levelState().cameraRenderState.pos) > 256*256) continue;
                        int color = variant.objective().color;
                        Gizmos.line(start, end, color, 3).setAlwaysOnTop();
                        double dx = b.x()-a.x(), dz = b.z()-a.z(), len = Math.hypot(dx,dz);
                        if (len > 0) {
                            Vec3 side = new Vec3(-dz/len*radius, 0, dx/len*radius);
                            Gizmos.line(start.add(side), end.add(side), color, 1).setAlwaysOnTop();
                            Gizmos.line(start.subtract(side), end.subtract(side), color, 1).setAlwaysOnTop();
                        }
                        lastRenderedSegments++;
                    }
                }
            }
        });
    }
}
