package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.optimization.CityProposal;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.EnumSet;

public final class PlannerScreen extends PlannerBaseScreen {
    private static final Identifier MAP = Identifier.fromNamespaceAndPath("dejvax_city_planner", "survey_map");
    final EnumSet<Category> visible = EnumSet.allOf(Category.class);
    private DynamicTexture texture;
    private Survey displayed;
    private int revision = -1, ticks, selected = -1;
    private double zoom = 1, panX, panY, pressX, pressY;
    private boolean fitted, dragging, moved, heightView;
    private Button start, pause, stop, save, library, missing, apply;
    private Button planning;
    private Button optimization;
    private int pickEndpoint;
    private RoadPlan texturePlan;
    private int textureVariant = -2;
    private boolean texturePreview;
    private int focusPlace = -1;
    private CityProposal.Preview textureOptimization;
    private boolean textureAfter,textureOptimizationVisible;
    private record DirectionMarker(int index,byte direction) {}
    private final java.util.List<DirectionMarker> directionMarkers=new java.util.ArrayList<>();
    public PlannerScreen() { super("Dejvax City Planner · World Scanner"); }
    private int mapRight() { return width - 162; }
    private int mapBottom() { return height - 52; }
    @Override protected void init() {
        int gap = 4, w = (width - 24 - 6 * gap) / 7;
        start = button("Nový sken", 12, 35, w, () -> minecraft.gui.setScreen(new ScanSetupScreen(this)));
        pause = button("Pauza", 12 + (w + gap), 35, w, () -> app.job.pauseOrResume());
        stop = button("Ukončit", 12 + 2 * (w + gap), 35, w, () -> { app.job.cancel(); app.status = "Sken ukončen. Částečný průzkum lze uložit."; });
        save = button("Uložit", 12 + 3 * (w + gap), 35, w, app::save);
        library = button("Uložené", 12 + 4 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new SurveyLibraryScreen(this)));
        missing = button("Chunky", 12 + 5 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new MissingChunksScreen(this)));
        button("Vrstvy", 12 + 6 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new LayersScreen(this)));
        int side = width - 150;
        button(heightView ? "Mapa: výšky" : "Mapa: objekty", side, 65, 138, () -> { heightView = !heightView; invalidateTexture(); rebuildWidgets(); });
        planning = button("Plánování silnic", side, 88, 138, () -> minecraft.gui.setScreen(new RoadPlanningScreen(this)));
        optimization=button("Optimalizace města",side,111,138,()->minecraft.gui.setScreen(new OptimizationScreen(this)));
        button(net.minecraft.network.chat.Component.translatable("cityplanner.tablet.menu").getString(),side,134,138,()->minecraft.gui.setScreen(new TabletScreen(this)));
        apply = button("Detail / oprava", side, height - 76, 138, () -> minecraft.gui.setScreen(new ObjectDetailScreen(this, selected)));
        updateButtons(); updateTexture();
    }
    public void resetView() { displayed = null; selected = -1; fitted = false; }
    void pickEndpoint(int point) { pickEndpoint = point; }
    void focusPlace(int index) { focusPlace = index; }
    int selectedIndex(){return selected;}
    void invalidateTexture() { revision = -1; }
    private void updateButtons() {
        var job = app.job; boolean active = job != null && job.active();
        start.active = library.active = !app.busy && !active;
        pause.active = stop.active = active;
        pause.setMessage(Component.literal(job != null && job.state() == ScanJob.State.PAUSED ? "Pokračovat" : "Pauza"));
        save.active = !app.busy && job != null && !active;
        missing.active = app.survey() != null;
        boolean editable = job != null && job.state() == ScanJob.State.COMPLETE && selected >= 0 && app.survey().categories[selected] != Category.UNKNOWN.ordinal();
        apply.active = editable;
        planning.active = job != null && job.state() == ScanJob.State.COMPLETE;
        optimization.active=planning.active;
    }
    @Override public void tick() { updateButtons(); if (++ticks % 5 == 0) updateTexture(); }
    private void updateTexture() {
        Survey s = app.survey(); if (s == null) return;
        if (displayed != s) {
            if (texture != null) minecraft.getTextureManager().release(MAP);
            displayed = s; selected = -1; fitted = false; revision = -1;
            texture = new DynamicTexture("City Planner survey", s.bounds.width(), s.bounds.depth(), false);
            minecraft.getTextureManager().register(MAP, texture);
        } else if (texture == null) {
            texture = new DynamicTexture("City Planner survey", s.bounds.width(), s.bounds.depth(), false);
            minecraft.getTextureManager().register(MAP, texture); revision = -1;
        }
        var planner = app.planning;
        var opt=app.optimization;
        if(textureOptimization!=opt.preview||textureAfter!=opt.after||textureOptimizationVisible!=opt.visible){textureOptimization=opt.preview;textureAfter=opt.after;textureOptimizationVisible=opt.visible;revision=-1;}
        if (texturePlan != planner.plan || textureVariant != planner.selectedVariant || texturePreview != planner.mapPreview) {
            texturePlan = planner.plan; textureVariant = planner.selectedVariant; texturePreview = planner.mapPreview; revision = -1;
        }
        if (revision == s.revision) return;
        var pixels = texture.getPixels();
        int[] routeColors = new int[s.bounds.size()];
        if (planner.mapPreview && planner.plan != null && !opt.visible) {
            int radius = planner.plan.settings().width()/2;
            for (int v = 0; v < planner.plan.variants().size(); v++) {
                if (planner.selectedVariant >= 0 && planner.selectedVariant != v) continue;
                var variant = planner.plan.variants().get(v);
                for (var point : variant.points()) for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
                    int x = point.x()-s.bounds.minX()+dx, z = point.z()-s.bounds.minZ()+dz;
                    if (x>=0 && x<s.bounds.width() && z>=0 && z<s.bounds.depth()) routeColors[z*s.bounds.width()+x] = variant.objective().color;
                }
            }
        }
        if(opt.visible&&opt.after&&opt.preview!=null)for(var change:opt.preview.changes())routeColors[change.index()]=opt.preview.feasible()?change.category().color:0xFFFF7171;
        byte[] arrows=s.roadDirections;
        if(opt.visible&&opt.after&&opt.preview!=null){arrows=arrows.clone();for(var change:opt.preview.changes())arrows[change.index()]=change.direction();}
        directionMarkers.clear();int foundDirections=0;
        for (int i = 0; i < s.bounds.size(); i++) {
            Category type = s.category(i); int x = i % s.bounds.width(), z = i / s.bounds.width();
            int color = visible.contains(type) ? type.color : 0xFF182331;
            if (type == Category.UNKNOWN && visible.contains(type)) color = ((x / 8 + z / 8) % 2 == 0) ? 0xFF293342 : 0xFF364356;
            else if (heightView && visible.contains(type) && s.heights[i] != Short.MIN_VALUE) {
                float t = (float)(s.heights[i] - s.bounds.minY()) / Math.max(1, s.bounds.maxY() - s.bounds.minY());
                int r = (int)(45 + t * 190), g = (int)(78 + t * 155), b = (int)(100 + t * 125);
                color = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
            if (s.protectedLand.get(i) && (x+z)%4 == 0) color = 0xFFFF6978;
            if (routeColors[i] != 0) color = routeColors[i];
            pixels.setPixel(x, z, color);
            if(arrows[i]!=0&&directionMarkers.size()<100&&foundDirections++%3==0)directionMarkers.add(new DirectionMarker(i,arrows[i]));
        }
        texture.upload(); revision = s.revision;
    }
    private double scale() { return Math.min((mapRight() - 12.0) / displayed.bounds.width(), (mapBottom() - 65.0) / displayed.bounds.depth()) * zoom; }
    private double originX() { return (12 + mapRight()) / 2.0 - displayed.bounds.width() * scale() / 2 + panX; }
    private double originY() { return (65 + mapBottom()) / 2.0 - displayed.bounds.depth() * scale() / 2 + panY; }
    private boolean onMap(double x, double y) { return x >= 12 && x < mapRight() && y >= 65 && y < mapBottom(); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt);
        g.fill(12, 65, mapRight(), mapBottom(), 0xFF111E2C);
        g.outline(12, 65, mapRight() - 12, mapBottom() - 65, 0xFF324357);
        Survey s = app.survey();
        if (s != null && displayed == s && texture != null) {
            if (!fitted) { zoom = 1; panX = panY = 0; fitted = true; }
            if (focusPlace >= 0) {
                selected = focusPlace; focusPlace = -1; zoom = 2;
                panX = (displayed.bounds.width()/2.0-(selected%displayed.bounds.width()+0.5))*scale();
                panY = (displayed.bounds.depth()/2.0-(selected/displayed.bounds.width()+0.5))*scale();
            }
            int x = (int)originX(), y = (int)originY();
            g.enableScissor(12, 65, mapRight(), mapBottom());
            g.blit(MAP, x, y, x + Math.max(1, (int)(s.bounds.width() * scale())), y + Math.max(1, (int)(s.bounds.depth() * scale())), 0, 1, 0, 1);
            if (selected >= 0) {
                int sx = (int)(originX() + (selected % s.bounds.width()) * scale()), sy = (int)(originY() + (selected / s.bounds.width()) * scale());
                int size = Math.max(3, (int)Math.ceil(scale())); g.outline(sx, sy, size, size, 0xFFFFFFFF);
                int region = s.regions[selected];
                if (region >= 0 && region < s.objects.size()) {
                    var object = s.objects.get(region);
                    g.outline((int)(originX() + (object.minX() - s.bounds.minX()) * scale()), (int)(originY() + (object.minZ() - s.bounds.minZ()) * scale()),
                            Math.max(1, (int)((object.maxX() - object.minX() + 1) * scale())), Math.max(1, (int)((object.maxZ() - object.minZ() + 1) * scale())), 0xFF7BD9B3);
                }
            }
            if (app.planning.network != null && app.planning.mapPreview) {
                int count = 0;
                for (int end : app.planning.network.deadEnds()) { if (++count > 128) break; marker(g, end, "", 0xFFFF7373); }
                for (var plot : app.planning.network.plots()) { if (++count > 256) break; marker(g, plot.representative(), "+", 0xFF85EBA2); }
                for (int building : app.planning.network.isolatedBuildings()) { if (++count > 320) break; marker(g, building, "!", 0xFFFFAD7B); }
            }
            if (app.planning.from >= 0) marker(g, app.planning.from, "A", 0xFFFFE08A);
            if (app.planning.to >= 0) marker(g, app.planning.to, "B", 0xFF85D8FF);
            for(int k=0;k<app.planning.waypoints.size();k++)marker(g,app.planning.waypoints.get(k),"V"+(k+1),0xFFFF99DC);
            if(app.optimization.visible&&app.optimization.preview!=null) {
                var opt=app.optimization;marker(g,opt.preview.proposal().location(),opt.after?"PO":"PŘED",opt.after?0xFF69E9AD:0xFFFFC46B);
            }
            for(var arrow:directionMarkers)marker(g,arrow.index(),switch(arrow.direction()){case 1->"→";case 2->"↓";case 3->"←";default->"↑";},app.optimization.visible&&app.optimization.after?0xFF69E9AD:0xFF85D8FF);
            g.disableScissor();
            text(g, "N ↑   ·   " + s.bounds.width() + " × " + s.bounds.depth() + " bloků", 18, 70, mapRight() - 24, TEXT);
            inspect(g, s);
        } else {
            text(g, "Začni tlačítkem Nový sken.", 24, 90, mapRight() - 36, TEXT);
            text(g, "Výběr ve světě: [ a ]", 24, 106, mapRight() - 36, MUTED);
        }
        String progress = s == null ? "Svět pouze pro čtení" : stateName() + " · " + (100L * s.visited / s.bounds.size()) + "% · " + s.objects.size() + " objektů · " + s.missing.size() + " chybějících chunků";
        text(g, progress, 12, height - 42, width - 24, ACCENT);
        String message = pickEndpoint > 0 ? "Klikni na mapu: bod " + (pickEndpoint == 1 ? "A" : "B") + " pro novou silnici." : app.planning.busy() ? app.planning.progressText() : app.status;
        text(g, message, 12, height - 29, width - 24, MUTED);
        text(g, "Kolečko: zoom · tažení: posun · klik: objekt · pravé tlačítko: celá mapa · Esc: zavřít", 12, height - 15, width - 24, MUTED);
    }
    private void marker(GuiGraphicsExtractor g, int index, String label, int color) {
        int x = (int)(originX()+(index%displayed.bounds.width()+0.5)*scale());
        int y = (int)(originY()+(index/displayed.bounds.width()+0.5)*scale());
        g.outline(x-3,y-3,7,7,color);
        if (!label.isEmpty()) g.text(font,label,x+5,y-4,color,false);
    }
    private String stateName() {
        return switch (app.job.state()) {
            case SCANNING -> "Skenování"; case ANALYZING -> "Analýza"; case PAUSED -> "Pozastaveno";
            case COMPLETE -> "Dokončeno"; case CANCELLED -> "Ukončeno";
        };
    }
    private void inspect(GuiGraphicsExtractor g, Survey s) {
        int x = width - 150, y = 160, maxY = height - 84;
        if (selected < 0) { text(g, "Vyber bod na mapě.", x, y, 138, MUTED); return; }
        String[] lines = {
                s.category(selected).label,
                "X " + s.bounds.x(selected) + " · Z " + s.bounds.z(selected),
                s.heights[selected] == Short.MIN_VALUE ? "Výška: bez dat" : "Výška Y: " + s.heights[selected],
                s.overrides[selected] >= 0 ? "Ručně opraveno" : "Jistota: " + s.confidence[selected] + " %",
                s.surface[selected].replace("minecraft:", ""),
                s.regions[selected] < 0 || s.regions[selected] >= s.objects.size() ? "Bez objektu" : "Plocha: " + s.objects.get(s.regions[selected]).area() + " bloků²"
        };
        for (String line : lines) { if (y + 9 > maxY) break; text(g, line, x, y, 138, y == 138 ? ACCENT : TEXT); y += 12; }
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (displayed != null && onMap(event.x(), event.y())) {
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) { zoom = 1; panX = panY = 0; return true; }
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) { dragging = true; moved = false; pressX = event.x(); pressY = event.y(); return true; }
        }
        return super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            if (Math.hypot(event.x() - pressX, event.y() - pressY) > 3) moved = true;
            if (moved) { panX += dx; panY += dy; } return true;
        }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) {
            dragging = false;
            if (!moved && displayed != null && onMap(event.x(), event.y())) {
                int x = (int)Math.floor((event.x() - originX()) / scale()), z = (int)Math.floor((event.y() - originY()) / scale());
                selected = x >= 0 && z >= 0 && x < displayed.bounds.width() && z < displayed.bounds.depth() ? z * displayed.bounds.width() + x : -1;
                if (pickEndpoint > 0 && selected >= 0) {
                    if(pickEndpoint==3)app.planning.addWaypoint(selected);else app.planning.endpoints(pickEndpoint == 1 ? selected : app.planning.from, pickEndpoint == 2 ? selected : app.planning.to);
                    pickEndpoint = 0;
                    minecraft.gui.setScreen(new RoadPlanningScreen(this)); return true;
                }
                updateButtons();
            }
            return true;
        }
        return super.mouseReleased(event);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (displayed != null && onMap(x, y)) {
            double old = scale(), bx = (x - originX()) / old, bz = (y - originY()) / old;
            zoom = Math.clamp(zoom * Math.pow(1.2, vertical), 0.25, 32);
            panX += x - (originX() + bx * scale()); panY += y - (originY() + bz * scale()); return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public void removed() {
        if (texture != null) { minecraft.getTextureManager().release(MAP); texture = null; }
        dragging = false;
    }
}
