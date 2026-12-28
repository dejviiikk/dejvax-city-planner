package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class TrafficAnnotationScreen extends PlannerBaseScreen {
    private static final String[] DIRECTIONS={Texts.get("cityplanner.legacy.211"),Texts.get("cityplanner.legacy.212"),Texts.get("cityplanner.legacy.213"),Texts.get("cityplanner.legacy.214"),Texts.get("cityplanner.legacy.215")};
    private final Screen parent;
    private final String[] values;
    private int direction;
    private String error="";
    TrafficAnnotationScreen(Screen parent,int index){super(Texts.get("cityplanner.legacy.209"));this.parent=parent;var s=app.survey();if(index<0)index=0;values=new String[]{""+s.bounds.x(index),""+s.bounds.z(index),""+s.bounds.x(index),""+s.bounds.z(index)};direction=s.roadDirections[index];}
    @Override protected void init(){
        int left=width/2-175;String[] labels={Texts.get("cityplanner.legacy.111"),Texts.get("cityplanner.legacy.112"),Texts.get("cityplanner.legacy.113"),Texts.get("cityplanner.legacy.114")};
        for(int i=0;i<4;i++){int index=i;var field=addRenderableWidget(new EditBox(font,left+i%2*180,60+i/2*35,170,20,Component.literal(labels[i])));field.setValue(values[i]);field.setMaxLength(10);field.setResponder(v->values[index]=v);}
        button(Texts.get("cityplanner.legacy.210")+DIRECTIONS[direction],left,126,350,()->{direction=(direction+1)%5;rebuildWidgets();});
        button(Texts.get("cityplanner.legacy.083"),left,height-28,90,this::onClose);
        button(Texts.get("cityplanner.legacy.216"),left+150,height-28,200,()->{
            try{int x1=Integer.parseInt(values[0]),z1=Integer.parseInt(values[1]),x2=Integer.parseInt(values[2]),z2=Integer.parseInt(values[3]);
                int count=app.survey().annotateTraffic(Math.min(x1,x2),Math.min(z1,z2),Math.max(x1,x2),Math.max(z1,z2),(byte)direction);
                if(count==0){error=Texts.get("cityplanner.legacy.218");return;}
                app.status=Texts.get("cityplanner.legacy.217")+count+Texts.get("cityplanner.legacy.132");minecraft.gui.setScreen(parent);
            }catch(IllegalArgumentException e){error=Texts.get("cityplanner.legacy.219");}
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);int left=width/2-175;
        text(g,Texts.get("cityplanner.legacy.109"),left,47,350,MUTED);text(g,Texts.get("cityplanner.legacy.110"),left,82,350,MUTED);
        text(g,Texts.get("cityplanner.legacy.220"),left,158,350,ACCENT);
        text(g,Texts.get("cityplanner.legacy.221"),left,173,350,MUTED);
        text(g,error,12,height-44,width-24,0xFFFF9990);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
