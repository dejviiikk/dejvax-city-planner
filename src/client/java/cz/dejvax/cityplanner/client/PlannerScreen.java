package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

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

public class PlannerScreen extends PlannerBaseScreen {
    final boolean advanced;
    private boolean recommendations = true;
    private String widgetState;
    private java.util.List<CityProposal> shownProposals = java.util.List.of();
    private Object lastReport;
    private int sampled, coverageRevision = -1;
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
    public PlannerScreen() { this(true); }
    public PlannerScreen(boolean advanced) { super(tr(advanced ? "advanced_title" : "title")); this.advanced = advanced; }
    private int sideWidth() { return Math.min(150, Math.max(108, width / 4)); }
    private int mapRight() { return width - sideWidth() - 12; }
    private int mapBottom() { return height - 52; }
    @Override protected void init() {
        if (!advanced) { initSimple(); updateTexture(); return; }
        int gap = 4, w = (width - 24 - 6 * gap) / 7;
        start = button(Texts.get("cityplanner.legacy.017"), 12, 35, w, () -> minecraft.gui.setScreen(new ScanSetupScreen(this)));
        pause = button(Texts.get("cityplanner.legacy.018"), 12 + (w + gap), 35, w, () -> app.job.pauseOrResume());
        stop = button(Texts.get("cityplanner.legacy.019"), 12 + 2 * (w + gap), 35, w, () -> { app.job.cancel(); app.status = Texts.get("cityplanner.legacy.020"); });
        save = button(Texts.get("cityplanner.legacy.021"), 12 + 3 * (w + gap), 35, w, app::save);
        library = button(Texts.get("cityplanner.legacy.022"), 12 + 4 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new SurveyLibraryScreen(this)));
        missing = button(Texts.get("cityplanner.legacy.023"), 12 + 5 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new MissingChunksScreen(this)));
        button(Texts.get("cityplanner.legacy.024"), 12 + 6 * (w + gap), 35, w, () -> minecraft.gui.setScreen(new LayersScreen(this)));
        int side = width - 150;
        button(heightView ? Texts.get("cityplanner.legacy.025") : Texts.get("cityplanner.legacy.026"), side, 65, 138, () -> { heightView = !heightView; invalidateTexture(); rebuildWidgets(); });
        planning = button(Texts.get("cityplanner.legacy.027"), side, 88, 138, () -> minecraft.gui.setScreen(new RoadPlanningScreen(this)));
        optimization=button(Texts.get("cityplanner.legacy.028"),side,111,138,()->minecraft.gui.setScreen(new OptimizationScreen(this)));
        button(net.minecraft.network.chat.Component.translatable("cityplanner.tablet.menu").getString(),side,134,138,()->minecraft.gui.setScreen(new TabletSettingsScreen(this)));
        apply = button(Texts.get("cityplanner.legacy.029"), side, height - 76, 138, () -> minecraft.gui.setScreen(new ObjectDetailScreen(this, selected)));
        updateButtons(); updateTexture();
    }
    private void initSimple() {
        int side = mapRight() + 8, w = width - side - 12;
        button("⚙", width - 110, 5, 22, () -> minecraft.gui.setScreen(new TabletSettingsScreen(this)));
        start = button(tr("analyze"), 12, 35, Math.min(180, width - 150), app::scanAroundPlayer);
        button(tr("recommendations"), side, 65, w, () -> { recommendations = !recommendations; rebuildWidgets(); });
        button(tr("my_city"), side, 89, w, () -> minecraft.gui.setScreen(new SurveyLibraryScreen(this)));
        save = button(tr("save"), side, 113, w, app::save);
        if (app.survey() != null && !app.survey().missing.isEmpty())
            button(tr("continue"), side, 137, w, () -> { app.continueScan(); rebuildWidgets(); }).active = !app.busy && !app.job.active();
        if (app.job != null && app.job.active()) {
            button(tr(app.job.state() == ScanJob.State.PAUSED ? "resume" : "pause"), 198, 35, 75, () -> { app.job.pauseOrResume(); rebuildWidgets(); });
        } else if (app.optimization.visible) {
            button(tr("hide_highlight"),198,35,110,()->{app.optimization.visible=false;rebuildWidgets();});
        }
        int y = recommendationTop();
        int capacity = Math.min(3, Math.max(0, (mapBottom()-y+2)/24));
        shownProposals = app.optimization.report == null ? java.util.List.of() : app.optimization.report.proposals().stream()
            .filter(p -> p.problem() != CityProposal.Problem.UNUSED_LAND).limit(capacity).toList();
        if (recommendations) for (var proposal : shownProposals) {
            if (y + 22 > mapBottom()) break;
            button(tr("problem." + proposal.problem().name().toLowerCase(java.util.Locale.ROOT)), side, y, w, () -> {
                app.optimization.select(proposal); app.optimization.after = true;
                focusPlace(proposal.location()); minecraft.gui.setScreen(null);
            }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(proposal.reason())));
            y += 24;
        }
        lastReport = app.optimization.report;
        widgetState = simpleWidgetState();
        start.active = !app.busy && (app.job == null || !app.job.active());
        save.active = !app.busy && app.job != null && !app.job.active();
    }
    private int recommendationTop() { return app.survey()!=null && !app.survey().missing.isEmpty() ? 163 : 141; }
    private String simpleWidgetState() {
        return app.busy + ":" + app.optimization.visible + ":" + (app.job == null ? "none" : app.job.state()) + ":" + (app.survey() == null ? 0 : app.survey().missing.size());
    }
    public void resetView() { displayed = null; selected = -1; fitted = false; }
    void pickEndpoint(int point) { pickEndpoint = point; }
    void focusPlace(int index) { focusPlace = index; }
    int selectedIndex(){return selected;}
    void invalidateTexture() { revision = -1; }
    private void updateButtons() {
        if (!advanced) { return; }
        var job = app.job; boolean active = job != null && job.active();
        start.active = library.active = !app.busy && !active;
        pause.active = stop.active = active;
        pause.setMessage(Component.literal(job != null && job.state() == ScanJob.State.PAUSED ? Texts.get("cityplanner.legacy.030") : Texts.get("cityplanner.legacy.018")));
        save.active = !app.busy && job != null && !active;
        missing.active = app.survey() != null;
        boolean editable = job != null && job.state() == ScanJob.State.COMPLETE && selected >= 0 && app.survey().categories[selected] != Category.UNKNOWN.ordinal();
        apply.active = editable;
        planning.active = job != null && job.state() == ScanJob.State.COMPLETE;
        optimization.active=planning.active;
    }
    @Override public void tick() {
        updateButtons();
        if (++ticks % 5 == 0) {
            updateTexture();
            if (!advanced && (lastReport != app.optimization.report || !java.util.Objects.equals(widgetState, simpleWidgetState()))) rebuildWidgets();
        }
    }
    private void updateTexture() {
        Survey s = app.survey(); if (s == null) return;
        if (displayed != s) {
            if (texture != null) minecraft.getTextureManager().release(MAP);
            displayed = s; selected = -1; fitted = false; revision = -1; coverageRevision = -1;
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
        if(opt.visible&&opt.after&&opt.preview!=null)for(var change:opt.preview.changes())routeColors[change.index()]=opt.preview.feasible()?(advanced?change.category().color:0xFFFFD35A):0xFFFF7171;
        byte[] arrows=s.roadDirections;
        if(opt.visible&&opt.after&&opt.preview!=null){arrows=arrows.clone();for(var change:opt.preview.changes())arrows[change.index()]=change.direction();}
        directionMarkers.clear();int foundDirections=0;
        for (int i = 0; i < s.bounds.size(); i++) {
            Category type = s.category(i); int x = i % s.bounds.width(), z = i / s.bounds.width();
            int color = visible.contains(type) ? (advanced ? type.color : simpleColor(type)) : 0xFF182331;
            if (type == Category.UNKNOWN && visible.contains(type)) color = ((x / 8 + z / 8) % 2 == 0) ? 0xFF293342 : 0xFF364356;
            else if (heightView && visible.contains(type) && s.heights[i] != Short.MIN_VALUE) {
                float t = (float)(s.heights[i] - s.bounds.minY()) / Math.max(1, s.bounds.maxY() - s.bounds.minY());
                int r = (int)(45 + t * 190), g = (int)(78 + t * 155), b = (int)(100 + t * 125);
                color = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
            if (advanced && s.protectedLand.get(i) && (x+z)%4 == 0) color = 0xFFFF6978;
            if (routeColors[i] != 0) color = routeColors[i];
            pixels.setPixel(x, z, color);
            if(advanced&&arrows[i]!=0&&directionMarkers.size()<100&&foundDirections++%3==0)directionMarkers.add(new DirectionMarker(i,arrows[i]));
        }
        texture.upload(); revision = s.revision;
    }
    private int simpleColor(Category category) {
        return switch (category) {
            case WATER -> 0xFF428FCB;
            case ROAD, PARKING -> 0xFF303A43;
            case DRIVEWAY -> 0xFF646972;
            case FENCE -> 0xFFAD8766;
            case BUILDING -> 0xFFEDE5CC;
            case SIDEWALK -> 0xFFB7B6A1;
            case FOREST -> 0xFF39835E;
            case UNKNOWN -> 0xFF293342;
            default -> 0xFF78AE72;
        };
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
            if (advanced && selected >= 0) {
                int sx = (int)(originX() + (selected % s.bounds.width()) * scale()), sy = (int)(originY() + (selected / s.bounds.width()) * scale());
                int size = Math.max(3, (int)Math.ceil(scale())); g.outline(sx, sy, size, size, 0xFFFFFFFF);
                int region = s.regions[selected];
                if (region >= 0 && region < s.objects.size()) {
                    var object = s.objects.get(region);
                    g.outline((int)(originX() + (object.minX() - s.bounds.minX()) * scale()), (int)(originY() + (object.minZ() - s.bounds.minZ()) * scale()),
                            Math.max(1, (int)((object.maxX() - object.minX() + 1) * scale())), Math.max(1, (int)((object.maxZ() - object.minZ() + 1) * scale())), 0xFF7BD9B3);
                }
            }
            if (advanced && app.planning.network != null && app.planning.mapPreview) {
                int count = 0;
                for (int end : app.planning.network.deadEnds()) { if (++count > 128) break; marker(g, end, "", 0xFFFF7373); }
                for (var plot : app.planning.network.plots()) { if (++count > 256) break; marker(g, plot.representative(), "+", 0xFF85EBA2); }
                for (int building : app.planning.network.isolatedBuildings()) { if (++count > 320) break; marker(g, building, "!", 0xFFFFAD7B); }
            }
            if (advanced && app.planning.from >= 0) marker(g, app.planning.from, "A", 0xFFFFE08A);
            if (advanced && app.planning.to >= 0) marker(g, app.planning.to, "B", 0xFF85D8FF);
            if (advanced) for(int k=0;k<app.planning.waypoints.size();k++)marker(g,app.planning.waypoints.get(k),"V"+(k+1),0xFFFF99DC);
            if(app.optimization.visible&&app.optimization.preview!=null) {
                var opt=app.optimization;marker(g,opt.preview.proposal().location(),opt.after?Texts.get("cityplanner.legacy.055"):Texts.get("cityplanner.legacy.054"),opt.after?0xFF69E9AD:0xFFFFC46B);
            }
            for(var arrow:directionMarkers)marker(g,arrow.index(),switch(arrow.direction()){case 1->"→";case 2->"↓";case 3->"←";default->"↑";},app.optimization.visible&&app.optimization.after?0xFF69E9AD:0xFF85D8FF);
            if (minecraft.player != null) {
                int px = minecraft.player.blockPosition().getX() - s.bounds.minX(), pz = minecraft.player.blockPosition().getZ() - s.bounds.minZ();
                if (px >= 0 && pz >= 0 && px < s.bounds.width() && pz < s.bounds.depth()) marker(g, pz*s.bounds.width()+px, tr("you"), 0xFFFFFFFF);
            }
            if (!advanced && recommendations) for (var proposal : shownProposals) marker(g, proposal.location(), "!", 0xFFFFD35A);
            g.disableScissor();
            if (advanced) text(g, Texts.get("cityplanner.legacy.032") + s.bounds.width() + " × " + s.bounds.depth() + Texts.get("cityplanner.legacy.033"), 18, 70, mapRight() - 24, TEXT);
            if (advanced) inspect(g, s);
        } else {
            text(g, tr("welcome"), 24, 90, mapRight() - 36, TEXT);
            text(g, tr("default_area"), 24, 106, mapRight() - 36, MUTED);
        }
        if (!advanced) { renderSimple(g, s); return; }
        if (s != null && coverageRevision != s.revision) { sampled = s.sampledCells(); coverageRevision = s.revision; }
        String progress = s == null ? tr("ready") : tr("coverage",stateName(),100L*s.visited/s.bounds.size(),100L*sampled/s.bounds.size());
        text(g, progress, 12, height - 42, width - 24, ACCENT);
        String message = pickEndpoint > 0 ? Texts.get("cityplanner.legacy.039") + (pickEndpoint == 1 ? "A" : "B") + Texts.get("cityplanner.legacy.040") : app.planning.busy() ? app.planning.progressText() : app.status;
        text(g, message, 12, height - 29, width - 24, MUTED);
        text(g, Texts.get("cityplanner.legacy.041"), 12, height - 15, width - 24, MUTED);
    }
    private void renderSimple(GuiGraphicsExtractor g, Survey s) {
        int side = mapRight() + 8, w = width - side - 12;
        if (s != null) {
            int x = 18, rows = 1;
            String[] keys = {"terrain", "water", "roads", "buildings", "route"};
            int[] colors = {0xFF78AE72,0xFF428FCB,0xFF303A43,0xFFEDE5CC,0xFFFFD35A};
            for (String key : keys) {
                int itemWidth = font.width(tr(key))+16;
                if (x+itemWidth>mapRight()) { rows++; x=18; }
                x+=itemWidth;
            }
            int y = mapBottom()-rows*12-2; x=18;
            g.fill(13,y-3,mapRight()-1,mapBottom()-1,0xDD172331);
            for (int i=0;i<keys.length;i++) {
                String label=tr(keys[i]); int itemWidth=font.width(label)+16;
                if (x+itemWidth>mapRight()) { x=18; y+=12; }
                g.fill(x,y,x+7,y+7,colors[i]); text(g,label,x+10,y,itemWidth-10,TEXT); x+=itemWidth;
            }
        }
        if (recommendations && shownProposals.isEmpty()) text(g, tr(app.optimization.busy() ? "preparing" : "no_recommendations"), side,recommendationTop(),w,MUTED);
        String progress = tr("default_area");
        if (s != null) {
            if (coverageRevision != s.revision) { sampled = s.sampledCells(); coverageRevision = s.revision; }
            String task = tr("state."+app.job.state().name().toLowerCase(java.util.Locale.ROOT));
            progress = tr("coverage", task, 100L*s.visited/s.bounds.size(), 100L*sampled/s.bounds.size());
        }
        text(g, progress,12,height-42,width-24,ACCENT);
        text(g, s != null && sampled < s.bounds.size() ? tr("incomplete") : tr("ready"),12,height-29,width-24,MUTED);
        text(g,tr("controls"),12,height-15,width-24,MUTED);
    }
    private void marker(GuiGraphicsExtractor g, int index, String label, int color) {
        int x = (int)(originX()+(index%displayed.bounds.width()+0.5)*scale());
        int y = (int)(originY()+(index/displayed.bounds.width()+0.5)*scale());
        g.outline(x-3,y-3,7,7,color);
        if (!label.isEmpty()) g.text(font,label,x+5,y-4,color,false);
    }
    private String stateName() {
        return switch (app.job.state()) {
            case SCANNING -> Texts.get("cityplanner.legacy.042"); case ANALYZING -> Texts.get("cityplanner.legacy.043"); case PAUSED -> Texts.get("cityplanner.legacy.044");
            case COMPLETE -> Texts.get("cityplanner.legacy.045"); case CANCELLED -> Texts.get("cityplanner.legacy.046");
        };
    }
    private void inspect(GuiGraphicsExtractor g, Survey s) {
        int x = width - 150, y = 160, maxY = height - 84;
        if (selected < 0) { text(g, Texts.get("cityplanner.legacy.047"), x, y, 138, MUTED); return; }
        String[] lines = {
                Texts.label(s.category(selected).label),
                "X " + s.bounds.x(selected) + " · Z " + s.bounds.z(selected),
                s.heights[selected] == Short.MIN_VALUE ? Texts.get("cityplanner.legacy.048") : Texts.get("cityplanner.legacy.049") + s.heights[selected],
                s.overrides[selected] >= 0 ? Texts.get("cityplanner.legacy.050") : Texts.get("cityplanner.legacy.051") + s.confidence[selected] + " %",
                s.surface[selected].replace("minecraft:", ""),
                s.regions[selected] < 0 || s.regions[selected] >= s.objects.size() ? Texts.get("cityplanner.legacy.052") : Texts.get("cityplanner.legacy.053") + s.objects.get(s.regions[selected]).area() + Texts.get("cityplanner.legacy.034")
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
