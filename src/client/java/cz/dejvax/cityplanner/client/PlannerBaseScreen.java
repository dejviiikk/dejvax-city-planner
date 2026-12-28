package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class PlannerBaseScreen extends Screen {
    protected static final int TEXT = 0xFFE5EBF2, MUTED = 0xFF9AAABD, ACCENT = 0xFF7BD9B3;
    protected final CityPlannerClient app = CityPlannerClient.INSTANCE;
    protected PlannerBaseScreen(String title) { super(Component.literal(Texts.label(title))); }
    static String tr(String key, Object... args) { return Component.translatable("cityplanner.ui." + key, args).getString(); }
    protected Button button(String text, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(Texts.label(text)), b -> action.run()).bounds(x, y, w, 20).build());
    }
    protected void text(GuiGraphicsExtractor g, String text, int x, int y, int maxWidth, int color) {
        g.text(font, font.plainSubstrByWidth(Texts.label(text), Math.max(1, maxWidth)), x, y, color, false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xFF0D1520);
        g.fill(0, 0, width, 29, 0xFF172331);
        text(g, title.getString(), 12, 11, width - 95, TEXT);
        text(g, net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("dejvax_city_planner").orElseThrow()
                .getMetadata().getVersion().getFriendlyString().replace("-beta", " BETA"), width - 84, 11, 80, ACCENT);
        super.extractRenderState(g, mx, my, delta);
    }
    @Override public boolean isPauseScreen() { return false; }
}
