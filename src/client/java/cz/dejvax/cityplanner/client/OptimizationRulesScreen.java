package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.optimization.OptimizationRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class OptimizationRulesScreen extends PlannerBaseScreen {
    private final OptimizationScreen parent;
    private final String[] values;
    private final String[] labels={"Min. šířka silnice (lichá)","Poměr objížďky","Max. mezera spojení","Limit přístupu k budově","Min. plocha parkoviště","Min. rozestup křižovatek"};
    private String error="";
    OptimizationRulesScreen(OptimizationScreen parent){super("Pravidla optimalizace města");this.parent=parent;var r=app.optimization.rules;values=new String[]{""+r.minimumRoadWidth(),""+r.detourRatio(),""+r.maximumConnectionGap(),""+r.accessDistance(),""+r.minimumParkingArea(),""+r.junctionSpacing()};}
    @Override protected void init(){
        int left=width/2-175;
        for(int i=0;i<6;i++) {int index=i;var field=addRenderableWidget(new EditBox(font,left+i%2*180,60+i/2*38,170,20,Component.literal(labels[i])));field.setValue(values[i]);field.setMaxLength(8);field.setResponder(v->values[index]=v);}
        button("Zpět",left,height-28,90,this::onClose);
        button("Použít pravidla",left+190,height-28,160,()->{
            try{app.optimization.configure(new OptimizationRules(Integer.parseInt(values[0]),Double.parseDouble(values[1].replace(',','.')),Integer.parseInt(values[2]),Integer.parseInt(values[3]),Integer.parseInt(values[4]),Integer.parseInt(values[5])));minecraft.gui.setScreen(parent);}
            catch(IllegalArgumentException e){error="Neplatné hodnoty. Šířka lichá 1–15; poměr 1.2–10; mezera/přístup ≤64; plocha 16–4096; křižovatky 3–32.";}
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);int left=width/2-175;for(int i=0;i<6;i++)text(g,labels[i],left+i%2*180,48+i/2*38,170,MUTED);text(g,error,12,height-44,width-24,0xFFFF9990);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
