package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.storage.PlanArchive;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

final class ApprovedPlansScreen extends PlannerBaseScreen {
    private final Screen parent;private List<PlanArchive.Summary> plans=List.of();private boolean requested;private int page;
    ApprovedPlansScreen(Screen parent){super(Component.translatable("cityplanner.approved.title").getString());this.parent=parent;}
    private int rows(){return Math.max(1,(height-112)/24);}
    @Override protected void init(){
        if(!requested){requested=true;app.listApprovals(list->{plans=list;if(minecraft.gui.screen()==this)rebuildWidgets();});}
        for(int row=0;row<rows()&&page*rows()+row<plans.size();row++){
            var plan=plans.get(page*rows()+row);button(plan.approvedAt()+" · "+plan.title()+" · "+plan.changes(),12,62+row*24,width-24,()->app.exportApproved(plan.path())).active=!app.busy;
        }
        button(Component.translatable("gui.back").getString(),12,height-28,90,this::onClose);
        button("<",width-92,height-28,34,()->{page--;rebuildWidgets();}).active=page>0;
        button(">",width-52,height-28,34,()->{page++;rebuildWidgets();}).active=(page+1)*rows()<plans.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);text(g,Component.translatable("cityplanner.approved.help").getString(),12,41,width-24,ACCENT);text(g,app.status,12,height-44,width-24,MUTED);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
