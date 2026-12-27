package cz.dejvax.cityplanner.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class TrafficAnnotationScreen extends PlannerBaseScreen {
    private static final String[] DIRECTIONS={"Neurčeno / obousměrně","Východ (+X)","Jih (+Z)","Západ (-X)","Sever (-Z)"};
    private final Screen parent;
    private final String[] values;
    private int direction;
    private String error="";
    TrafficAnnotationScreen(Screen parent,int index){super("Ruční označení dopravního režimu");this.parent=parent;var s=app.survey();if(index<0)index=0;values=new String[]{""+s.bounds.x(index),""+s.bounds.z(index),""+s.bounds.x(index),""+s.bounds.z(index)};direction=s.roadDirections[index];}
    @Override protected void init(){
        int left=width/2-175;String[] labels={"První roh X","První roh Z","Druhý roh X","Druhý roh Z"};
        for(int i=0;i<4;i++){int index=i;var field=addRenderableWidget(new EditBox(font,left+i%2*180,60+i/2*35,170,20,Component.literal(labels[i])));field.setValue(values[i]);field.setMaxLength(10);field.setResponder(v->values[index]=v);}
        button("Směr: "+DIRECTIONS[direction],left,126,350,()->{direction=(direction+1)%5;rebuildWidgets();});
        button("Zpět",left,height-28,90,this::onClose);
        button("Uložit označení do mapy",left+150,height-28,200,()->{
            try{int x1=Integer.parseInt(values[0]),z1=Integer.parseInt(values[1]),x2=Integer.parseInt(values[2]),z2=Integer.parseInt(values[3]);
                int count=app.survey().annotateTraffic(Math.min(x1,x2),Math.min(z1,z2),Math.max(x1,x2),Math.max(z1,z2),(byte)direction);
                if(count==0){error="V obdélníku nejsou rozpoznané silnice ani parkoviště.";return;}
                app.status="Dopravní poznámka: "+count+" buněk. Ulož průzkum.";minecraft.gui.setScreen(parent);
            }catch(IllegalArgumentException e){error="Zadej celé souřadnice uvnitř nasnímané oblasti.";}
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);int left=width/2-175;
        text(g,"První roh X / Z",left,47,350,MUTED);text(g,"Druhý roh X / Z (včetně)",left,82,350,MUTED);
        text(g,"Pouze poznámka v mapě pro silniční buňky v obdélníku.",left,158,350,ACCENT);
        text(g,"Nemění značení ani provoz ve světě. Směr ověř ručně.",left,173,350,MUTED);
        text(g,error,12,height-44,width-24,0xFFFF9990);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
