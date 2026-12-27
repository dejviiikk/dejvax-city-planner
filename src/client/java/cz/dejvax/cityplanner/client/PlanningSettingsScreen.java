package cz.dejvax.cityplanner.client;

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
        super("Podmínky plánování silnic"); this.parent = parent; var config = app.planning.settings;
        slope = Double.toString(config.maxSlopePercent()); widthValue = Integer.toString(config.width());
        material=app.planning.materialProfile;
        avoid = config.avoidBuildings(); bridges = config.bridges(); forest = config.protectForests(); alignment = config.alignment();
    }
    @Override protected void init() {
        int left = width/2-175;
        var slopeBox = addRenderableWidget(new EditBox(font, left, 62, 170, 20, Component.literal("Maximální sklon v procentech")));
        slopeBox.setValue(slope); slopeBox.setResponder(v -> slope = v); slopeBox.setMaxLength(8);
        var widthBox = addRenderableWidget(new EditBox(font, left+180, 62, 170, 20, Component.literal("Šířka v blocích")));
        widthBox.setValue(widthValue); widthBox.setResponder(v -> widthValue = v); widthBox.setMaxLength(2);
        button("Budovy: " + (avoid ? "vyhýbat" : "povolit zásah"), left, 92, 170, () -> { avoid = !avoid; rebuildWidgets(); });
        button("Mosty: " + (bridges ? "povolit" : "zakázat"), left+180, 92, 170, () -> { bridges = !bridges; rebuildWidgets(); });
        button("Lesy: " + (forest ? "chránit" : "povolit zásah"), left, 118, 170, () -> { forest = !forest; rebuildWidgets(); });
        button("Tvar: " + (alignment == PlanningSettings.Alignment.STRAIGHT ? "rovnější" : "přirozený"), left+180, 118, 170, () -> {
            alignment = alignment == PlanningSettings.Alignment.STRAIGHT ? PlanningSettings.Alignment.NATURAL : PlanningSettings.Alignment.STRAIGHT; rebuildWidgets();
        });
        var materialBox=addRenderableWidget(new EditBox(font,left,174,350,18,Component.translatable("cityplanner.material")));
        materialBox.setMaxLength(256);materialBox.setValue(material);materialBox.setResponder(v->material=v);
        button("Zpět", left, height-28, 90, this::onClose);
        button("Použít nastavení", left+190, height-28, 160, () -> {
            try {
                try{cz.dejvax.cityplanner.storage.PlanArchive.validateMaterial(material);}catch(java.io.IOException e){throw new IllegalArgumentException(e);}
                app.planning.configure(new PlanningSettings(Double.parseDouble(slope.replace(',', '.').trim()), Integer.parseInt(widthValue.trim()), avoid, bridges, forest, alignment));
                app.planning.materialProfile=material;
                minecraft.gui.setScreen(parent);
            } catch (IllegalArgumentException e) { error = "Neplatné hodnoty: sklon 0–100 %, lichá šířka 1–15."; }
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt); int left = width/2-175;
        text(g, "Maximální sklon (%)", left, 48, 170, MUTED); text(g, "Šířka (lichý počet bloků)", left+180, 48, 170, MUTED);
        text(g, "Chráněné pozemky jsou vždy neprůchodné. Ochranu nastav v detailu mapy.", left, 148, 350, ACCENT);
        text(g, Component.translatable("cityplanner.material").getString(),left,162,350,MUTED);
        text(g, error, 12, height-44, width-24, 0xFFFF9990);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
