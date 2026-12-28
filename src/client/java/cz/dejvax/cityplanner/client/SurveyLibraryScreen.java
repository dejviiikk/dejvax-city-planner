package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class SurveyLibraryScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private List<Path> files = List.of();
    private int page;
    private boolean requested;
    SurveyLibraryScreen(PlannerScreen parent) { super(Texts.get("cityplanner.legacy.082")); this.parent = parent; }
    @Override protected void init() {
        if (!requested) { requested = true; app.list(paths -> { files = paths; if (minecraft.gui.screen() == this) rebuildWidgets(); }); }
        int rows = Math.max(1, (height - 110) / 24);
        for (int row = 0; row < rows && page * rows + row < files.size(); row++) {
            Path file = files.get(page * rows + row);
            String name = file.getFileName().toString();
            String label;
            try {
                long timestamp = Long.parseLong(name.substring(7, name.length() - 7));
                label = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
            } catch (IllegalArgumentException | DateTimeException e) { label = name; }
            button(label, 30, 60 + row * 24, width - 60, () -> { app.load(file); parent.resetView(); minecraft.gui.setScreen(parent); })
                    .active = !app.busy && (app.job == null || !app.job.active());
        }
        button(Texts.get("cityplanner.legacy.083"), 12, height - 28, 80, this::onClose);
        button("<", width - 100, height - 28, 38, () -> { page--; rebuildWidgets(); }).active = page > 0;
        button(">", width - 54, height - 28, 38, () -> { page++; rebuildWidgets(); }).active = (page + 1) * rows < files.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt);
        text(g, app.busy ? Texts.get("cityplanner.legacy.084") : files.isEmpty() ? Texts.get("cityplanner.legacy.085") : Texts.get("cityplanner.legacy.086") + files.size() + Texts.get("cityplanner.legacy.087"), 30, 40, width - 60, MUTED);
        text(g, app.status, 12, height - 42, width - 24, MUTED);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
