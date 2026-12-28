package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.optimization.CityProposal;
import cz.dejvax.cityplanner.scan.Survey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.gizmos.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class OptimizationPreview {
    private record Cell(double x,double y,double z,int color,byte direction) {}
    private record Frame(List<Cell> cells) {}
    private static volatile Frame frame=new Frame(List.of());
    private static CityProposal.Preview previous;
    private static Survey source;
    private static boolean lastAfter,lastVisible;
    public static volatile int lastRenderedCells;
    private OptimizationPreview() {}
    public static void publish(CityProposal.Preview preview,boolean after,boolean visible) {
        Survey survey=CityPlannerClient.INSTANCE.survey();
        if(previous==preview&&source==survey&&lastAfter==after&&lastVisible==visible)return;
        previous=preview;source=survey;lastAfter=after;lastVisible=visible;
        if(!visible||preview==null||survey==null){frame=new Frame(List.of());return;}
        List<Cell> cells=new ArrayList<>();int stride=Math.max(1,(preview.changes().size()+2999)/3000);
        for(int k=0;k<preview.changes().size();k+=stride) {
            var change=preview.changes().get(k);int i=change.index();
            if(survey.heights[i]==Short.MIN_VALUE)continue;
            int color=after?(preview.feasible()?0xFF69E9AD:0xFFFF7171):0xFFFFC46B;
            double y=after?change.y():survey.heights[i]+1.0;
            byte direction=after?change.direction():survey.roadDirections[i];
            cells.add(new Cell(survey.bounds.x(i)+0.5,y+0.07,survey.bounds.z(i)+0.5,color,direction));
        }
        // A blocked proposal still has a visible location, even when it has no route cells.
        int location=preview.proposal().location();
        if(cells.isEmpty() && survey.heights[location]!=Short.MIN_VALUE)
            cells.add(new Cell(survey.bounds.x(location)+0.5,survey.heights[location]+1.1,survey.bounds.z(location)+0.5,0xFFFFD35A,(byte)0));
        frame=new Frame(List.copyOf(cells));
    }
    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context->{
            lastRenderedCells=0;Frame current=frame;if(current.cells.isEmpty())return;
            try(var collector=context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
                for(var c:current.cells) {
                    Vec3 pos=new Vec3(c.x,c.y,c.z);if(pos.distanceToSqr(context.levelState().cameraRenderState.pos)>256*256)continue;
                    Gizmos.cuboid(new AABB(c.x-0.48,c.y,c.z-0.48,c.x+0.48,c.y+0.03,c.z+0.48),GizmoStyle.stroke(c.color,1.3f)).setAlwaysOnTop();
                    if(c.direction!=0) {
                        double dx=c.direction==1?0.35:c.direction==3?-0.35:0,dz=c.direction==2?0.35:c.direction==4?-0.35:0;
                        Gizmos.arrow(pos.add(-dx,0.04,-dz),pos.add(dx,0.04,dz),c.color,1.5f).setAlwaysOnTop();
                    }lastRenderedCells++;
                }
            }
        });
    }
}
