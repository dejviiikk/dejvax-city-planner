package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.planning.PlanningSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class PlanningSettingsScreen extends PlannerBaseScreen {
    private final RoadPlanningScreen parent;
    private String slope, widthValue, error = "";
    private String material;
    private boolean avoid, bridges, forest;
    private PlanningSettings.Alignment alignment;
    PlanningSettingsScreen(RoadPlanningScreen parent) {
        super(Texts.get("cityplanner.legacy.166")); this.parent = parent; var config = app.planning.settings;
        slope = Double.toString(config.maxSlopePercent()); widthValue = Integer.toString(config.width());
        material=app.planning.materialProfile;
        avoid = config.avoidBuildings(); bridges = config.bridges(); forest = config.protectForests(); alignment = config.alignment();
    }
    @Override protected void init() {
        int left = width/2-175;
        var slopeBox = addRenderableWidget(new EditBox(font, left, 62, 170, 20, Component.literal(Texts.get("cityplanner.legacy.206"))));
        slopeBox.setValue(slope); slopeBox.setResponder(v -> slope = v); slopeBox.setMaxLength(8);
        var widthBox = addRenderableWidget(new EditBox(font, left+180, 62, 170, 20, Component.literal(Texts.get("cityplanner.legacy.207"))));
        widthBox.setValue(widthValue); widthBox.setResponder(v -> widthValue = v); widthBox.setMaxLength(2);
        button(Texts.get("cityplanner.legacy.156") + (avoid ? Texts.get("cityplanner.legacy.160") : Texts.get("cityplanner.legacy.161")), left, 92, 170, () -> { avoid = !avoid; rebuildWidgets(); });
        button(Texts.get("cityplanner.legacy.158") + (bridges ? "povolit" : Texts.get("cityplanner.legacy.163")), left+180, 92, 170, () -> { bridges = !bridges; rebuildWidgets(); });
        button(Texts.get("cityplanner.legacy.157") + (forest ? Texts.get("cityplanner.legacy.162") : Texts.get("cityplanner.legacy.161")), left, 118, 170, () -> { forest = !forest; rebuildWidgets(); });
        button(Texts.get("cityplanner.legacy.159") + (alignment == PlanningSettings.Alignment.STRAIGHT ? Texts.get("cityplanner.legacy.164") : Texts.get("cityplanner.legacy.165")), left+180, 118, 170, () -> {
            alignment = alignment == PlanningSettings.Alignment.STRAIGHT ? PlanningSettings.Alignment.NATURAL : PlanningSettings.Alignment.STRAIGHT; rebuildWidgets();
        });
        var materialBox=addRenderableWidget(new EditBox(font,left,174,350,18,Component.translatable("cityplanner.material")));
        materialBox.setMaxLength(256);materialBox.setValue(material);materialBox.setResponder(v->material=v);
        button(Texts.get("cityplanner.legacy.083"), left, height-28, 90, this::onClose);
        button(Texts.get("cityplanner.legacy.169"), left+190, height-28, 160, () -> {
            try {
                try{cz.dejvax.cityplanner.storage.PlanArchive.validateMaterial(material);}catch(java.io.IOException e){throw new IllegalArgumentException(e);}
                app.planning.configure(new PlanningSettings(Double.parseDouble(slope.replace(',', '.').trim()), Integer.parseInt(widthValue.trim()), avoid, bridges, forest, alignment));
                app.planning.materialProfile=material;
                minecraft.gui.setScreen(parent);
            } catch (IllegalArgumentException e) { error = Texts.get("cityplanner.legacy.170"); }
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt); int left = width/2-175;
        text(g, Texts.get("cityplanner.legacy.168"), left, 48, 170, MUTED); text(g, Texts.get("cityplanner.legacy.167"), left+180, 48, 170, MUTED);
        text(g, Texts.get("cityplanner.legacy.171"), left, 148, 350, ACCENT);
        text(g, Component.translatable("cityplanner.material").getString(),left,162,350,MUTED);
        text(g, error, 12, height-44, width-24, 0xFFFF9990);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
