package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class ObjectDetailScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private final int index;
    private Category correction;
    ObjectDetailScreen(PlannerScreen parent, int index) {
        super(Texts.get("cityplanner.legacy.093")); this.parent = parent; this.index = index; correction = app.survey().category(index);
    }
    @Override protected void init() {
        int left = width / 2 - 175;
        button(Texts.get("cityplanner.legacy.191") + Texts.label(correction.label), left, height - 78, 220, () -> {
            int next = correction.ordinal() + 1; if (next >= Category.values().length) next = 2;
            correction = Category.values()[next]; rebuildWidgets();
        });
        button(Texts.get("cityplanner.legacy.096"), left + 230, height - 78, 120, () -> {
            app.survey().correctRegion(index, correction); app.status = Texts.get("cityplanner.legacy.098"); minecraft.gui.setScreen(parent);
        });
        button(Texts.get("cityplanner.legacy.083"), left, height - 28, 90, this::onClose);
        button(app.survey().protectedLand.get(index) ? Texts.get("cityplanner.legacy.095") : Texts.get("cityplanner.legacy.094"), left, height - 103, 350, () -> {
            var survey = app.survey(); survey.protectRegion(index, !survey.protectedLand.get(index));
            app.status = Texts.get("cityplanner.legacy.097"); minecraft.gui.setScreen(parent);
        });
        button(Texts.get("cityplanner.legacy.100"), left + 160, height - 28, 190, () -> {
            app.survey().clearCorrections(); app.status = Texts.get("cityplanner.legacy.099"); minecraft.gui.setScreen(parent);
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt); var s = app.survey(); int x = width / 2 - 175;
        String[] lines = {
                Texts.get("cityplanner.legacy.191") + Texts.label(s.category(index).label) + " · " + (s.overrides[index] >= 0 ? Texts.get("cityplanner.legacy.105") : Texts.get("cityplanner.legacy.106") + s.confidence[index] + " %"),
                "Bod: X " + s.bounds.x(index) + " / Z " + s.bounds.z(index) + " · Y " + s.heights[index],
                Texts.get("cityplanner.legacy.103") + s.surface[index],
                app.survey().protectedLand.get(index) ? Texts.get("cityplanner.legacy.102") : Texts.get("cityplanner.legacy.092")
        };
        int y = 43;
        for (String line : lines) { text(g, line, x, y, 350, TEXT); y += 14; }
        int id = s.regions[index];
        if (id >= 0 && id < s.objects.size()) {
            var r = s.objects.get(id);
            text(g, "Plocha " + r.area() + Texts.get("cityplanner.legacy.107") + (r.maxX() - r.minX() + 1) + " × " + (r.maxZ() - r.minZ() + 1), x, y, 350, ACCENT);
            text(g, "Rozsah X " + r.minX() + "…" + r.maxX() + " / Z " + r.minZ() + "…" + r.maxZ(), x, y + 14, 350, MUTED);
        }
        text(g, Texts.get("cityplanner.legacy.101"), x, height - 50, 350, MUTED);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
