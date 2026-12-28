package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import cz.dejvax.cityplanner.scan.Survey;
import java.util.List;

final class MissingChunksScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private final List<Survey.MissingChunk> chunks;
    private int page;
    MissingChunksScreen(PlannerScreen parent) {
        super(Texts.get("cityplanner.legacy.031")); this.parent = parent;
        chunks = app.survey() == null ? List.of() : List.copyOf(app.survey().missing);
    }
    private int rows() { return Math.max(1, (height - 112) / 14); }
    @Override protected void init() {
        button(Texts.get("cityplanner.legacy.083"), 12, height - 28, 70, this::onClose);
        button("Export CSV", 90, height - 28, 100, app::exportMissing).active = !app.busy && !chunks.isEmpty();
        button("<", width - 100, height - 28, 38, () -> { page--; rebuildWidgets(); }).active = page > 0;
        button(">", width - 54, height - 28, 38, () -> { page++; rebuildWidgets(); }).active = (page + 1) * rows() < chunks.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt);
        text(g, Texts.get("cityplanner.legacy.129") + chunks.size() + Texts.get("cityplanner.legacy.130"), 12, 40, width - 24, MUTED);
        for (int row = 0; row < rows() && page * rows() + row < chunks.size(); row++) {
            var c = chunks.get(page * rows() + row);
            text(g, "Chunk " + c.x() + ", " + c.z() + Texts.get("cityplanner.legacy.128") + (c.x() * 16) + " / Z " + (c.z() * 16), 20, 61 + row * 14, width - 40, TEXT);
        }
        text(g, app.status, 12, height - 42, width - 24, MUTED);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
