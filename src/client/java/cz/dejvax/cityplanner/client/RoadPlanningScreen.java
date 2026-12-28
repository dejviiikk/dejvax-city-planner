package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.planning.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class RoadPlanningScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private final PlanningController planner;
    private int page;
    private Button calculate, cancel;
    private final List<Button> choices = new ArrayList<>();
    private Object lastNetwork, lastPlan;
    RoadPlanningScreen(PlannerScreen parent) { super(Texts.get("cityplanner.legacy.134")); this.parent = parent; planner = app.planning; }
    private int rows() { return Math.max(1, (height-228)/23); }
    @Override protected void init() {
        lastNetwork = planner.network; lastPlan = planner.plan; choices.clear();
        int bw = (width-40)/5;
        button(Texts.get("cityplanner.legacy.138"), 12, 35, bw, () -> { parent.pickEndpoint(1); minecraft.gui.setScreen(parent); });
        button(Texts.get("cityplanner.legacy.139"), 18+bw, 35, bw, () -> { parent.pickEndpoint(2); minecraft.gui.setScreen(parent); });
        button(Texts.get("cityplanner.legacy.137"), 24+2*bw, 35, bw, () -> minecraft.gui.setScreen(new PlanningSettingsScreen(this)));
        calculate = button(Texts.get("cityplanner.legacy.140"), 30+3*bw, 35, bw, planner::calculate);
        cancel = button(Texts.get("cityplanner.legacy.143"), 36+4*bw, 35, bw, planner::cancel);
        var network = planner.network;
        if (network != null && planner.plan == null) {
            for (int row = 0; row < rows() && page*rows()+row < network.suggestions().size(); row++) {
                var suggestion = network.suggestions().get(page*rows()+row);
                var s = app.survey();
                choices.add(button(suggestion.reason()+" · "+Math.round(suggestion.distance())+" b · "+s.bounds.x(suggestion.from())+","+s.bounds.z(suggestion.from())+" → "+s.bounds.x(suggestion.to())+","+s.bounds.z(suggestion.to()),
                        12, 119+row*23, width-24, () -> { planner.endpoints(suggestion.from(), suggestion.to()); planner.calculate(); }));
            }
            button("<", width-94, 90, 36, () -> { page--; rebuildWidgets(); }).active = page>0;
            button(">", width-52, 90, 36, () -> { page++; rebuildWidgets(); }).active = (page+1)*rows()<network.suggestions().size();
        }
        if (planner.plan != null) {
            for (int i = 0; i < planner.plan.variants().size(); i++) {
                int index = i; var v = planner.plan.variants().get(i);
                button(Texts.label(v.objective().label), 12, 94+i*30, 138, () -> { planner.selectedVariant = index; minecraft.gui.setScreen(parent); }).active = v.found();
                button(net.minecraft.network.chat.Component.translatable("cityplanner.approve").getString(),width-92,94+i*30,80,()->app.approveRoad(index)).active=v.found()&&!app.busy;
            }
        }
        button(Texts.get("cityplanner.legacy.141")+planner.waypoints.size()+")",156,height-92,100,()->{parent.pickEndpoint(3);minecraft.gui.setScreen(parent);}).active=!planner.busy()&&planner.waypoints.size()<16;
        button(net.minecraft.network.chat.Component.translatable("cityplanner.clear_via").getString(),262,height-92,100,()->{planner.clearWaypoints();rebuildWidgets();}).active=!planner.busy()&&!planner.waypoints.isEmpty();
        int bottomWidth = (width-42)/4;
        button("Mapa", 12, height-28, bottomWidth, this::onClose);
        button(planner.mapPreview ? Texts.get("cityplanner.legacy.144") : Texts.get("cityplanner.legacy.145"), 18+bottomWidth, height-28, bottomWidth, () -> { planner.mapPreview = !planner.mapPreview; rebuildWidgets(); });
        button(planner.worldPreview ? Texts.get("cityplanner.legacy.146") : Texts.get("cityplanner.legacy.147"), 24+2*bottomWidth, height-28, bottomWidth, () -> { planner.worldPreview = !planner.worldPreview; rebuildWidgets(); });
        button(Texts.get("cityplanner.legacy.142"), 30+3*bottomWidth, height-28, bottomWidth, () -> { planner.selectedVariant = -1; minecraft.gui.setScreen(parent); }).active = planner.plan != null;
        if (planner.plan != null) button(Texts.get("cityplanner.legacy.089"), width-164, 64, 152, () -> { planner.plan = null; rebuildWidgets(); });
        else button(Texts.get("cityplanner.legacy.136"), 12, height-92, 136, () -> minecraft.gui.setScreen(new NetworkDetailsScreen(this, parent))).active = network != null;
        tick();
    }
    @Override public void tick() {
        if (lastNetwork != planner.network || lastPlan != planner.plan) { rebuildWidgets(); return; }
        calculate.active = !planner.busy() && planner.from >= 0 && planner.to >= 0;
        cancel.active = planner.busy(); for (var choice : choices) choice.active = !planner.busy();
    }
    private String point(int i) { return i < 0 ? Texts.get("cityplanner.legacy.155") : app.survey().bounds.x(i)+", "+app.survey().bounds.z(i); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt);
        text(g, "A: "+point(planner.from)+"   B: "+point(planner.to)+" · "+planner.settings.width()+" b · sklon ≤ "+planner.settings.maxSlopePercent()+" %", 12, 66, planner.plan == null ? width-24 : width-190, ACCENT);
        if (planner.plan == null) {
            var n = planner.network;
            if (n != null) {
                text(g, Texts.get("cityplanner.legacy.173")+n.components().size()+Texts.get("cityplanner.legacy.174")+n.deadEnds().size()+Texts.get("cityplanner.legacy.175")+n.boundaryEnds().size(), 12, 84, width-115, TEXT);
                text(g, Texts.get("cityplanner.legacy.177")+n.plots().size()+Texts.get("cityplanner.legacy.176")+n.isolatedBuildings().size(), 12, 100, width-115, TEXT);
                if (n.suggestions().isEmpty()) text(g, Texts.get("cityplanner.legacy.149"), 12, 123, width-24, MUTED);
            }
        } else {
            for (int i = 0; i < planner.plan.variants().size(); i++) {
                var v = planner.plan.variants().get(i); int y = 95+i*30;
                String first, second;
                if (!v.found()) { first = v.failure(); second = Texts.get("cityplanner.legacy.151"); }
                else {
                    var m = v.metrics();
                    first = String.format(Locale.ROOT, Texts.get("cityplanner.legacy.152"), m.length(), m.maxSlopePercent(), m.earthwork());
                    second = Texts.get("cityplanner.legacy.226")+m.buildingCells()+Texts.get("cityplanner.legacy.228")+m.forestCells()+Texts.get("cityplanner.legacy.229")+m.waterCells()+Texts.get("cityplanner.legacy.131");
                }
                text(g, first, 158, y, width-258, v.objective().color);
                text(g, second, 158, y+12, width-258, MUTED);
            }
            if (height >= 330) profile(g);
        }
        text(g, planner.progressText(), 12, height-66, width-24, ACCENT);
        text(g, Texts.get("cityplanner.legacy.150"), 12, height-49, width-24, MUTED);
    }
    private void profile(GuiGraphicsExtractor g) {
        double low=Double.POSITIVE_INFINITY, high=Double.NEGATIVE_INFINITY;
        for(var variant:planner.plan.variants()) for(var point:variant.points()) { low=Math.min(low,point.y()); high=Math.max(high,point.y()); }
        if(!Double.isFinite(low)) return;
        int left=46, right=width-18, top=208, bottom=height-94;
        text(g,Texts.get("cityplanner.legacy.172"),12,192,width-24,MUTED);
        g.fill(left,top,right,bottom,0xFF142230);
        text(g,String.format(Locale.ROOT,"%.1f",high),12,top,32,MUTED);
        text(g,String.format(Locale.ROOT,"%.1f",low),12,bottom-9,32,MUTED);
        for(var variant:planner.plan.variants()) {
            var points=variant.points(); if(points.size()<2) continue;
            double span=Math.max(1,high-low), pad=(1-(high-low)/span)/2;
            int previousX=left, previousY=(int)(bottom-3-(pad+(points.getFirst().y()-low)/span)*(bottom-top-6));
            int stride=Math.max(1,points.size()/512);
            for(int i=stride;i<points.size()+stride;i+=stride) {
                int index=Math.min(i,points.size()-1);
                int x=left+(int)((double)index/(points.size()-1)*(right-left-1));
                int y=(int)(bottom-3-(pad+(points.get(index).y()-low)/span)*(bottom-top-6));
                int steps=Math.max(Math.abs(x-previousX),Math.abs(y-previousY));
                for(int k=0;k<=steps;k++) {
                    double t=steps==0?0:(double)k/steps;
                    int px=(int)Math.round(previousX+(x-previousX)*t), py=(int)Math.round(previousY+(y-previousY)*t);
                    g.fill(px,py,px+1,py+1,variant.objective().color);
                }
                previousX=x;previousY=y;
                if(index==points.size()-1) break;
            }
        }
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
