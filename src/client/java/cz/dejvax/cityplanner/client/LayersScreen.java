package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class LayersScreen extends PlannerBaseScreen {
    private final PlannerScreen parent;
    LayersScreen(PlannerScreen parent) { super(Texts.get("cityplanner.legacy.090")); this.parent = parent; }
    @Override protected void init() {
        Category[] types = Category.values(); int left = width / 2 - 181;
        for (int i = 0; i < types.length; i++) {
            final Category type = types[i]; int x = left + (i % 2) * 184, y = 40 + (i / 2) * 23;
            button((parent.visible.contains(type) ? "[x] " : "[ ] ") + "■ " + Texts.label(type.label), x, y, 178, () -> {
                if (!parent.visible.remove(type)) parent.visible.add(type);
                parent.invalidateTexture(); rebuildWidgets();
            });
        }
        java.util.List<java.util.Set<Category>> groups=java.util.List.of(java.util.Set.of(Category.ROAD,Category.SIDEWALK,Category.PARKING,Category.SIGN),java.util.Set.of(Category.BUILDING),java.util.Set.of(Category.WATER),java.util.Set.of(Category.FOREST,Category.FARMLAND),java.util.Set.of(Category.LAND,Category.HILL,Category.VALLEY));
        String[] keys={"roads","buildings","water","vegetation","terrain"};int rowY=height-54;
        if(height>=300)for(int i=0;i<groups.size();i++){var group=groups.get(i);String key=keys[i];button(net.minecraft.network.chat.Component.translatable("cityplanner.layer."+key).getString(),12+i*(width-24)/5,rowY,(width-24)/5-3,()->{if(parent.visible.containsAll(group))parent.visible.removeAll(group);else parent.visible.addAll(group);parent.invalidateTexture();});}
        button(Texts.get("cityplanner.legacy.091"), left, height - 28, 110, () -> { parent.visible.addAll(java.util.EnumSet.allOf(Category.class)); parent.invalidateTexture(); rebuildWidgets(); });
        button(Texts.get("cityplanner.legacy.088"), left + 234, height - 28, 128, this::onClose);
    }
    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);int left=width/2-181;for(int i=0;i<Category.values().length;i++){var type=Category.values()[i];g.fill(left+i%2*184+3,44+i/2*23,left+i%2*184+8,54+i/2*23,type.color);}}
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
