package cz.dejvax.cityplanner.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class TabletSettingsScreen extends PlannerBaseScreen {
    private final PlannerScreen map;
    public TabletSettingsScreen(){this(new PlannerScreen(false));}
    public TabletSettingsScreen(PlannerScreen map){super(tr("settings"));this.map=map;}
    private Button nav(String key,int x,int y,int w,Runnable action){return addRenderableWidget(Button.builder(Component.translatable("cityplanner.tablet."+key),b->action.run()).bounds(x,y,w,22).build());}
    @Override protected void init(){
        int left=Math.max(16,width/2-210),w=(Math.min(420,width-32)-8)/2;int top=72;
        if (!map.advanced) {
            button(tr("advanced"),left,top,w*2+8,()->minecraft.gui.setScreen(new PlannerScreen(true)));
            nav("updates",left,top+30,w*2+8,()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)));
            button(tr("back_map"),left,height-30,w*2+8,()->minecraft.gui.setScreen(map));
            return;
        }
        nav("scan",left,top,w,()->minecraft.gui.setScreen(new ScanSetupScreen(map))).active=!app.busy&&(app.job==null||!app.job.active());
        nav("surveys",left+w+8,top,w,()->minecraft.gui.setScreen(new SurveyLibraryScreen(map))).active=!app.busy&&(app.job==null||!app.job.active());
        button(tr("advanced"),left,top+30,w,()->minecraft.gui.setScreen(new PlannerScreen(true)));
        nav("roads",left+w+8,top+30,w,()->minecraft.gui.setScreen(new RoadPlanningScreen(new PlannerScreen(true)))).active=complete();
        nav("reconstruction",left,top+60,w,()->minecraft.gui.setScreen(new OptimizationScreen(new PlannerScreen(true)))).active=complete();
        nav("approved",left+w+8,top+60,w,()->minecraft.gui.setScreen(new ApprovedPlansScreen(this))).active=!app.busy;
        nav("palette",left,top+90,w,()->minecraft.gui.setScreen(new PaletteScreen(this)));
        nav("updates",left+w+8,top+90,w,()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)));
        button(tr("back_map"),left,height-30,w*2+8,()->minecraft.gui.setScreen(map));
    }
    private boolean complete(){return app.job!=null&&app.job.state()==cz.dejvax.cityplanner.scan.ScanJob.State.COMPLETE;}
    @Override public void onClose() { minecraft.gui.setScreen(map); }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);text(g,Component.translatable("cityplanner.tablet.readonly").getString(),16,40,width-32,ACCENT);
        if(height>310)text(g,Component.translatable("cityplanner.tablet.mode."+(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dejvax_city_planner_tablet")&&net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.minecraft.resources.Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","availability"))?"shared":"client")).getString(),16,208,width-32,MUTED);
        text(g,app.status,16,height-49,width-32,MUTED);
    }
}
