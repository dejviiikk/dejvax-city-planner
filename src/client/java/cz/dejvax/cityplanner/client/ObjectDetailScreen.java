package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class ObjectDetailScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private final int index;
    private Category correction;
    ObjectDetailScreen(PlannerScreen parent, int index) {
        super("Informace o objektu / ruční oprava"); this.parent = parent; this.index = index; correction = app.survey().category(index);
    }
    @Override protected void init() {
        int left = width / 2 - 175;
        button("Typ: " + correction.label, left, height - 78, 220, () -> {
            int next = correction.ordinal() + 1; if (next >= Category.values().length) next = 2;
            correction = Category.values()[next]; rebuildWidgets();
        });
        button("Použít", left + 230, height - 78, 120, () -> {
            app.survey().correctRegion(index, correction); app.status = "Ruční oprava provedena. Ulož průzkum."; minecraft.gui.setScreen(parent);
        });
        button("Zpět", left, height - 28, 90, this::onClose);
        button(app.survey().protectedLand.get(index) ? "Zrušit ochranu pozemku" : "Chránit pozemek", left, height - 103, 350, () -> {
            var survey = app.survey(); survey.protectRegion(index, !survey.protectedLand.get(index));
            app.status = "Ochrana pozemku změněna. Ulož průzkum."; minecraft.gui.setScreen(parent);
        });
        button("Obnovit všechny odhady", left + 160, height - 28, 190, () -> {
            app.survey().clearCorrections(); app.status = "Ruční opravy odstraněny. Ulož průzkum."; minecraft.gui.setScreen(parent);
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt); var s = app.survey(); int x = width / 2 - 175;
        String[] lines = {
                "Typ: " + s.category(index).label + " · " + (s.overrides[index] >= 0 ? "ruční oprava" : "jistota " + s.confidence[index] + " %"),
                "Bod: X " + s.bounds.x(index) + " / Z " + s.bounds.z(index) + " · Y " + s.heights[index],
                "Povrch: " + s.surface[index],
                app.survey().protectedLand.get(index) ? "Pozemek je chráněný proti návrhům silnic." : "Objekty jsou souvislé plochy stejného rozpoznaného typu."
        };
        int y = 43;
        for (String line : lines) { text(g, line, x, y, 350, TEXT); y += 14; }
        int id = s.regions[index];
        if (id >= 0 && id < s.objects.size()) {
            var r = s.objects.get(id);
            text(g, "Plocha " + r.area() + " bloků² · půdorys " + (r.maxX() - r.minX() + 1) + " × " + (r.maxZ() - r.minZ() + 1), x, y, 350, ACCENT);
            text(g, "Rozsah X " + r.minX() + "…" + r.maxX() + " / Z " + r.minZ() + "…" + r.maxZ(), x, y + 14, 350, MUTED);
        }
        text(g, "Oprava ovlivní celý vybraný objekt, pouze v uložené mapě.", x, height - 50, 350, MUTED);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
