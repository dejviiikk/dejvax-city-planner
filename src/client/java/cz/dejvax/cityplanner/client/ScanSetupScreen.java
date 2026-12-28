package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.ScanBounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class ScanSetupScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    private final EditBox[] fields = new EditBox[8];
    private final String[] values = new String[8];
    private final String[] labels = {Texts.get("cityplanner.legacy.115"), Texts.get("cityplanner.legacy.116"), Texts.get("cityplanner.legacy.117"), Texts.get("cityplanner.legacy.118"), Texts.get("cityplanner.legacy.207"), Texts.get("cityplanner.legacy.208"), Texts.get("cityplanner.legacy.119"), Texts.get("cityplanner.legacy.120")};
    private boolean bySize = true;
    private String error = "";
    ScanSetupScreen(PlannerScreen parent) {
        super(Texts.get("cityplanner.legacy.108")); this.parent = parent;
        var pos = minecraft.player.blockPosition();
        int[] a = app.point1 == null ? new int[]{pos.getX(), pos.getZ()} : app.point1;
        int[] b = app.point2 == null ? new int[]{a[0] + 127, a[1] + 127} : app.point2;
        bySize = app.point2 == null;
        int[] defaults = {a[0], a[1], b[0], b[1], 128, 128, minecraft.level.getMinY(), minecraft.level.getMaxY()};
        for (int i = 0; i < defaults.length; i++) values[i] = Integer.toString(defaults[i]);
    }
    @Override protected void init() {
        int left = width / 2 - 174;
        button(Texts.get("cityplanner.legacy.104") + (bySize ? Texts.get("cityplanner.legacy.125") : Texts.get("cityplanner.legacy.126")), left, 36, 144, () -> { bySize = !bySize; rebuildWidgets(); });
        int[] sizes = {128, 256, 512};
        for (int n = 0; n < sizes.length; n++) {
            int size = sizes[n];
            button(Integer.toString(size), left + 150 + n * 66, 36, 60, () -> {
                bySize = true; values[4] = values[5] = Integer.toString(size); rebuildWidgets();
            });
        }
        for (int i = 0; i < fields.length; i++) {
            int col = i % 2, row = i / 2, x = left + col * 178, y = 77 + row * 32;
            var field = new EditBox(font, x, y, 168, 18, Component.literal(labels[i]));
            field.setMaxLength(10); field.setValue(values[i]);
            final int index = i; field.setResponder(v -> values[index] = v);
            field.active = !((i == 2 || i == 3) && bySize) && !((i == 4 || i == 5) && !bySize);
            fields[i] = addRenderableWidget(field);
        }
        button(Texts.get("cityplanner.legacy.083"), left, height - 27, 90, this::onClose);
        button(Texts.get("cityplanner.legacy.121"), left + 218, height - 27, 128, this::start).active = !app.busy && (app.job == null || !app.job.active());
    }
    private void start() {
        try {
            int x = number(0), z = number(1), x2, z2;
            if (bySize) {
                int w = number(4), d = number(5);
                if (w < 1 || w > 512 || d < 1 || d > 512) throw new IllegalArgumentException(Texts.get("cityplanner.legacy.122"));
                x2 = Math.addExact(x, w - 1); z2 = Math.addExact(z, d - 1);
            } else { x2 = number(2); z2 = number(3); }
            app.start(ScanBounds.between(x, z, x2, z2, number(6), number(7))); parent.resetView(); minecraft.gui.setScreen(parent);
        } catch (NumberFormatException e) { error = Texts.get("cityplanner.legacy.123"); }
        catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) { error = e.getMessage(); }
    }
    private int number(int i) { return Integer.parseInt(values[i].trim()); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        super.extractRenderState(g, mx, my, dt); int left = width / 2 - 174;
        for (int i = 0; i < labels.length; i++) text(g, labels[i], left + (i % 2) * 178, 66 + (i / 2) * 32, 168, fields[i].active ? MUTED : 0xFF556273);
        if (height >= 270) text(g, Texts.get("cityplanner.legacy.124"), left, 221, 348, MUTED);
        text(g, error, 12, height - 41, width - 24, 0xFFFF9990);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
