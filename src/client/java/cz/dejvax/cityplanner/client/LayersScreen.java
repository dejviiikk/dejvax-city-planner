package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class LayersScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    LayersScreen(PlannerScreen parent) { super("Mapové vrstvy"); this.parent = parent; }
    @Override protected void init() {
        Category[] types = Category.values(); int left = width / 2 - 181;
        for (int i = 0; i < types.length; i++) {
            final Category type = types[i]; int x = left + (i % 2) * 184, y = 40 + (i / 2) * 23;
            button((parent.visible.contains(type) ? "[x] " : "[ ] ") + type.label, x, y, 178, () -> {
                if (!parent.visible.remove(type)) parent.visible.add(type);
                parent.invalidateTexture(); rebuildWidgets();
            });
        }
        button("Vše zapnout", left, height - 28, 110, () -> { parent.visible.addAll(java.util.EnumSet.allOf(Category.class)); parent.invalidateTexture(); rebuildWidgets(); });
        button("Zpět na mapu", left + 234, height - 28, 128, this::onClose);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
