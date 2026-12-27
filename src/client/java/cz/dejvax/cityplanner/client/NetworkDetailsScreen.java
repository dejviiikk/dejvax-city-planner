package cz.dejvax.cityplanner.client;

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
        super("Silniční síť a rozvoj města"); this.parent = parent; this.map = map;
        var network = app.planning.network;
        if (network != null) {
            int largest = network.components().stream().max(java.util.Comparator.comparingInt(c -> c.cells())).map(c -> c.id()).orElse(-1);
            for (var c : network.components()) places.add(new Place(c.representative(), (c.id()==largest ? "Hlavní silniční síť" : "Oddělená silniční síť")+" · "+c.cells()+" buněk"));
            for (int i : network.deadEnds()) places.add(new Place(i,"Slepý konec ulice"));
            for (int i : network.boundaryEnds()) places.add(new Place(i,"Pokračování za hranici dat"));
            for (int i : network.isolatedBuildings()) places.add(new Place(i,"Izolovaná zástavba (>16 b od sítě)"));
            for (var plot : network.plots()) places.add(new Place(plot.representative(),"Rozvojová plocha · "+plot.area()+" bloků² · Y "+plot.minY()+"…"+plot.maxY()));
        }
    }
    private int rows() { return Math.max(1,(height-108)/23); }
    @Override protected void init() {
        var s=app.survey();
        for (int row=0; row<rows() && page*rows()+row<places.size(); row++) {
            var place=places.get(page*rows()+row);
            button(place.label+" · X "+s.bounds.x(place.index)+" / Z "+s.bounds.z(place.index),12,61+row*23,width-24,()->{
                map.focusPlace(place.index); minecraft.gui.setScreen(map);
            });
        }
        button("Zpět",12,height-28,80,this::onClose);
        button("<",width-96,height-28,36,()->{page--;rebuildWidgets();}).active=page>0;
        button(">",width-54,height-28,36,()->{page++;rebuildWidgets();}).active=(page+1)*rows()<places.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractRenderState(g,mx,my,dt); text(g,"Vyber místo pro zobrazení na mapě · "+places.size()+" nalezených míst",12,40,width-24,ACCENT);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
