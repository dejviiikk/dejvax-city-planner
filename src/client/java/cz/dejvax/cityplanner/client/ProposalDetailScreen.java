package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.optimization.CityProposal;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.*;

final class ProposalDetailScreen extends PlannerBaseScreen {
    private final OptimizationScreen parent;
    private final PlannerScreen map;
    private final CityProposal proposal;
    private int scroll,contentHeight;
    private Object lastPreview;
    ProposalDetailScreen(OptimizationScreen parent,PlannerScreen map,CityProposal proposal){super(Texts.label(proposal.solution().label));this.parent=parent;this.map=map;this.proposal=proposal;}
    @Override protected void init(){
        lastPreview=app.optimization.preview;int bw=(width-42)/4;
        button(Texts.get("cityplanner.legacy.240"),12,height-28,bw,()->{app.optimization.after=false;app.optimization.visible=true;}).active=lastPreview!=null;
        button(Texts.get("cityplanner.legacy.241"),18+bw,height-28,bw,()->{app.optimization.after=true;app.optimization.visible=true;}).active=lastPreview!=null;
        button(Texts.get("cityplanner.legacy.148"),24+2*bw,height-28,bw,()->{app.optimization.visible=true;map.focusPlace(proposal.location());minecraft.gui.setScreen(map);}).active=lastPreview!=null;
        button(Texts.get("cityplanner.legacy.083"),30+3*bw,height-28,bw,this::onClose);
        button(app.optimization.visible?Texts.get("cityplanner.legacy.245"):Texts.get("cityplanner.legacy.244"),12,35,140,()->{app.optimization.visible=!app.optimization.visible;rebuildWidgets();}).active=lastPreview!=null;
        button(Texts.get("cityplanner.legacy.246"),width-150,35,138,()->app.exportProposal()).active=lastPreview!=null&&!app.busy;
        button(Component.translatable("cityplanner.approve").getString(),width/2-65,35,130,app::approveProposal).active=app.optimization.preview!=null&&app.optimization.preview.feasible()&&!app.busy;
    }
    @Override public void tick(){if(lastPreview!=app.optimization.preview)rebuildWidgets();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);var opt=app.optimization;
        List<String> paragraphs=new ArrayList<>();
        paragraphs.add(Texts.get("cityplanner.legacy.222")+Texts.label(proposal.problem().label));
        paragraphs.add(Texts.get("cityplanner.legacy.223")+proposal.reason());
        for(String change:proposal.changes())paragraphs.add(Texts.get("cityplanner.legacy.224")+change);
        var preview=opt.preview;
        if(preview==null)paragraphs.add(opt.status);
        else {
            var impact=preview.impact();
            paragraphs.add(Texts.get("cityplanner.legacy.127")+(opt.after?Texts.get("cityplanner.legacy.243"):Texts.get("cityplanner.legacy.242"))+tr("unchanged_suffix"));
            paragraphs.add(preview.feasible()?Texts.get("cityplanner.legacy.247"):Texts.get("cityplanner.legacy.248"));
            paragraphs.add("Dopad: "+impact.cells()+Texts.get("cityplanner.legacy.238")+impact.changedSurface()+Texts.get("cityplanner.legacy.239")+Math.round(impact.earthwork())+Texts.get("cityplanner.legacy.035"));
            paragraphs.add(Texts.get("cityplanner.legacy.227")+impact.buildings()+Texts.get("cityplanner.legacy.230")+impact.forest()+Texts.get("cityplanner.legacy.231")+impact.water()+Texts.get("cityplanner.legacy.232")+impact.protectedCells()+Texts.get("cityplanner.legacy.233")+impact.unknown()+Texts.get("cityplanner.legacy.234")+impact.outside()+".");
            if(proposal.from()!=proposal.to())paragraphs.add(Texts.get("cityplanner.legacy.235")+distance(proposal.beforeDistance())+Texts.get("cityplanner.legacy.237")+(preview.changes().isEmpty()?Texts.get("cityplanner.legacy.154"):distance(preview.afterDistance()))+tr("geometry_suffix"));
            if(!preview.limitation().isBlank())paragraphs.add(Texts.get("cityplanner.legacy.225")+preview.limitation());
        }
        paragraphs.add(Texts.get("cityplanner.legacy.249"));
        int y=66-scroll;g.enableScissor(12,62,width-12,height-58);
        for(String paragraph:paragraphs){for(var line:font.split(Component.literal(paragraph),width-34)){g.text(font,line,16,y,TEXT,false);y+=12;}y+=8;}
        g.disableScissor();contentHeight=y+scroll-66;
        text(g,Texts.get("cityplanner.legacy.250"),12,height-45,width-24,ACCENT);
    }
    private String distance(double value){return Double.isFinite(value)?String.format(Locale.ROOT,Texts.get("cityplanner.legacy.153"),value):Texts.get("cityplanner.legacy.236");}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){scroll=Math.clamp(scroll-(int)(vertical*28),0,Math.max(0,contentHeight-(height-124)));return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
