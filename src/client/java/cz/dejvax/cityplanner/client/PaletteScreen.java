package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class PaletteScreen extends PlannerBaseScreen {
    private final Screen parent;
    private String blockId="";private int category;
    PaletteScreen(Screen parent){super(Component.translatable("cityplanner.palette.title").getString());this.parent=parent;}
    @Override protected void init(){
        var field=addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font,20,104,width-40,20,Component.translatable("cityplanner.palette.block")));field.setValue(blockId);field.setMaxLength(256);field.setResponder(v->blockId=v);
        button(Component.translatable("cityplanner.layer."+new String[]{"roads","sidewalks","signs"}[category]).getString(),20,130,(width-44)/2,()->{category=(category+1)%3;rebuildWidgets();});
        button(Component.translatable("cityplanner.palette.toggle").getString(),24+(width-44)/2,130,(width-44)/2,()->app.editPalette(blockId,category)).active=!app.busy;
        button(Component.translatable("cityplanner.palette.reload").getString(),20,156,width-40,app::reloadPalette).active=!app.busy;
        button(Component.translatable("gui.back").getString(),20,height-30,width-40,this::onClose);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);text(g,"config/dejvax-city-planner-palettes.json",20,43,width-40,ACCENT);text(g,Component.translatable("cityplanner.palette.help").getString(),20,63,width-40,MUTED);text(g,Texts.get("cityplanner.legacy.251")+app.palette.roads().size()+Texts.get("cityplanner.legacy.252")+app.palette.sidewalks().size()+Texts.get("cityplanner.legacy.253")+app.palette.signs().size(),20,82,width-40,TEXT);text(g,app.status,20,height-50,width-40,MUTED);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
