package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.optimization.OptimizationRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class OptimizationRulesScreen extends PlannerBaseScreen {
    private final OptimizationScreen parent;
    private final String[] values;
    private final String[] labels={Texts.get("cityplanner.legacy.198"),Texts.get("cityplanner.legacy.196"),Texts.get("cityplanner.legacy.197"),Texts.get("cityplanner.legacy.199"),Texts.get("cityplanner.legacy.200"),Texts.get("cityplanner.legacy.201")};
    private String error="";
    OptimizationRulesScreen(OptimizationScreen parent){super(Texts.get("cityplanner.legacy.195"));this.parent=parent;var r=app.optimization.rules;values=new String[]{""+r.minimumRoadWidth(),""+r.detourRatio(),""+r.maximumConnectionGap(),""+r.accessDistance(),""+r.minimumParkingArea(),""+r.junctionSpacing()};}
    @Override protected void init(){
        int left=width/2-175;
        for(int i=0;i<6;i++) {int index=i;var field=addRenderableWidget(new EditBox(font,left+i%2*180,60+i/2*38,170,20,Component.literal(labels[i])));field.setValue(values[i]);field.setMaxLength(8);field.setResponder(v->values[index]=v);}
        button(Texts.get("cityplanner.legacy.083"),left,height-28,90,this::onClose);
        button(Texts.get("cityplanner.legacy.202"),left+190,height-28,160,()->{
            try{app.optimization.configure(new OptimizationRules(Integer.parseInt(values[0]),Double.parseDouble(values[1].replace(',','.')),Integer.parseInt(values[2]),Integer.parseInt(values[3]),Integer.parseInt(values[4]),Integer.parseInt(values[5])));minecraft.gui.setScreen(parent);}
            catch(IllegalArgumentException e){error=Texts.get("cityplanner.legacy.203");}
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);int left=width/2-175;for(int i=0;i<6;i++)text(g,labels[i],left+i%2*180,48+i/2*38,170,MUTED);text(g,error,12,height-44,width-24,0xFFFF9990);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
