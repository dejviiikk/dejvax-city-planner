package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.ArrayList;
import java.util.List;

final class NetworkDetailsScreen extends PlannerBaseScreen {
    private record Place(int index, String label) {}
    private final RoadPlanningScreen parent;
    private final PlannerScreen map;
    private final List<Place> places = new ArrayList<>();
    private int page;
    NetworkDetailsScreen(RoadPlanningScreen parent, PlannerScreen map) {
        super(Texts.get("cityplanner.legacy.135")); this.parent = parent; this.map = map;
        var network = app.planning.network;
        if (network != null) {
            int largest = network.components().stream().max(java.util.Comparator.comparingInt(c -> c.cells())).map(c -> c.id()).orElse(-1);
            for (var c : network.components()) places.add(new Place(c.representative(), (c.id()==largest ? Texts.get("cityplanner.legacy.180") : Texts.get("cityplanner.legacy.181"))+" · "+c.cells()+Texts.get("cityplanner.legacy.131")));
            for (int i : network.deadEnds()) places.add(new Place(i,Texts.get("cityplanner.legacy.182")));
            for (int i : network.boundaryEnds()) places.add(new Place(i,Texts.get("cityplanner.legacy.183")));
            for (int i : network.isolatedBuildings()) places.add(new Place(i,Texts.get("cityplanner.legacy.184")));
            for (var plot : network.plots()) places.add(new Place(plot.representative(),Texts.get("cityplanner.legacy.185")+plot.area()+Texts.get("cityplanner.legacy.186")+plot.minY()+"…"+plot.maxY()));
        }
    }
    private int rows() { return Math.max(1,(height-108)/23); }
    @Override protected void init() {
        var s=app.survey();
        for (int row=0; row<rows() && page*rows()+row<places.size(); row++) {
            var place=places.get(page*rows()+row);
            button(Texts.label(place.label)+" · X "+s.bounds.x(place.index)+" / Z "+s.bounds.z(place.index),12,61+row*23,width-24,()->{
                map.focusPlace(place.index); minecraft.gui.setScreen(map);
            });
        }
        button(Texts.get("cityplanner.legacy.083"),12,height-28,80,this::onClose);
        button("<",width-96,height-28,36,()->{page--;rebuildWidgets();}).active=page>0;
        button(">",width-54,height-28,36,()->{page++;rebuildWidgets();}).active=(page+1)*rows()<places.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractRenderState(g,mx,my,dt); text(g,Texts.get("cityplanner.legacy.178")+places.size()+Texts.get("cityplanner.legacy.179"),12,40,width-24,ACCENT);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
