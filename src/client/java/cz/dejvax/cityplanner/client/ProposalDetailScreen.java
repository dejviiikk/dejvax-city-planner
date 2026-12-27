package cz.dejvax.cityplanner.client;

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
    ProposalDetailScreen(OptimizationScreen parent,PlannerScreen map,CityProposal proposal){super(proposal.solution().label);this.parent=parent;this.map=map;this.proposal=proposal;}
    @Override protected void init(){
        lastPreview=app.optimization.preview;int bw=(width-42)/4;
        button("Před",12,height-28,bw,()->{app.optimization.after=false;app.optimization.visible=true;}).active=lastPreview!=null;
        button("Po",18+bw,height-28,bw,()->{app.optimization.after=true;app.optimization.visible=true;}).active=lastPreview!=null;
        button("Mapa / náhled",24+2*bw,height-28,bw,()->{app.optimization.visible=true;map.focusPlace(proposal.location());minecraft.gui.setScreen(map);}).active=lastPreview!=null;
        button("Zpět",30+3*bw,height-28,bw,this::onClose);
        button(app.optimization.visible?"Skrýt náhled":"Zapnout náhled",12,35,140,()->{app.optimization.visible=!app.optimization.visible;rebuildWidgets();}).active=lastPreview!=null;
        button("Export návrhu",width-150,35,138,()->app.exportProposal()).active=lastPreview!=null&&!app.busy;
        button(Component.translatable("cityplanner.approve").getString(),width/2-65,35,130,app::approveProposal).active=app.optimization.preview!=null&&app.optimization.preview.feasible()&&!app.busy;
    }
    @Override public void tick(){if(lastPreview!=app.optimization.preview)rebuildWidgets();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);var opt=app.optimization;
        List<String> paragraphs=new ArrayList<>();
        paragraphs.add("Problém: "+proposal.problem().label);
        paragraphs.add("Důvod: "+proposal.reason());
        for(String change:proposal.changes())paragraphs.add("Potřebná změna: "+change);
        var preview=opt.preview;
        if(preview==null)paragraphs.add(opt.status);
        else {
            var impact=preview.impact();
            paragraphs.add("Zobrazení: "+(opt.after?"PO – navržený stav":"PŘED – nasnímaný stav")+". Svět se nemění.");
            paragraphs.add(preview.feasible()?"Koridor prošel kontrolou zapnutých ochran; návrh stále vyžaduje ruční posouzení.":"Návrh nesplňuje všechna omezení nebo nemá ověřenou trasu.");
            paragraphs.add("Dopad: "+impact.cells()+" dotčených buněk; "+impact.changedSurface()+" změn povrchu/režimu; zemní úpravy ~"+Math.round(impact.earthwork())+" bloků³.");
            paragraphs.add("Okolí: budovy "+impact.buildings()+", les "+impact.forest()+", voda "+impact.water()+", chráněné "+impact.protectedCells()+", neznámé "+impact.unknown()+", mimo mapu "+impact.outside()+".");
            if(proposal.from()!=proposal.to())paragraphs.add("Vzdálenost před: "+distance(proposal.beforeDistance())+"; po: "+(preview.changes().isEmpty()?"bez řešení":distance(preview.afterDistance()))+". Jde o geometrický model, nikoli dopravní prognózu.");
            if(!preview.limitation().isBlank())paragraphs.add("Omezení: "+preview.limitation());
        }
        paragraphs.add("Realizace není součástí 0.3.0. Ani náhled Po, export nebo změna dopravní poznámky nebourá stavby a nepovoluje demolici.");
        int y=66-scroll;g.enableScissor(12,62,width-12,height-58);
        for(String paragraph:paragraphs){for(var line:font.split(Component.literal(paragraph),width-34)){g.text(font,line,16,y,TEXT,false);y+=12;}y+=8;}
        g.disableScissor();contentHeight=y+scroll-66;
        text(g,"Kolečko: posun detailu · před/po ovládá mapový i světový náhled",12,height-45,width-24,ACCENT);
    }
    private String distance(double value){return Double.isFinite(value)?String.format(Locale.ROOT,"%.1f b",value):"bez spojení";}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){scroll=Math.clamp(scroll-(int)(vertical*28),0,Math.max(0,contentHeight-(height-124)));return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
