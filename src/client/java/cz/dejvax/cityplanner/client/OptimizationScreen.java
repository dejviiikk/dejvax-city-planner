package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.optimization.CityProposal;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.List;

final class OptimizationScreen extends PlannerBaseScreen {
    private final PlannerScreen map;
    private int page,filter=-1;
    private Object lastReport;
    private boolean wasBusy;
    OptimizationScreen(PlannerScreen map){super("Existing City Optimization");this.map=map;}
    private int rows(){return Math.max(1,(height-144)/23);}
    private List<CityProposal> proposals(){return app.optimization.report==null?List.of():app.optimization.report.proposals().stream().filter(p->filter<0||p.problem().ordinal()==filter).toList();}
    @Override protected void init(){
        var opt=app.optimization;opt.tick(app.job,app.planning.settings);lastReport=opt.report;wasBusy=opt.busy();
        button(filter<0?"Typ: všechny":"Typ: "+CityProposal.Problem.values()[filter].label,12,35,width-122,()->{filter++;if(filter>=CityProposal.Problem.values().length)filter=-1;page=0;rebuildWidgets();});
        button("Přepočítat",width-104,35,92,opt::analyze).active=!opt.busy();
        var list=proposals();page=Math.min(page,Math.max(0,(list.size()-1)/rows()));
        for(int row=0;row<rows()&&page*rows()+row<list.size();row++) {
            var proposal=list.get(page*rows()+row);var b=app.survey().bounds;
            button(proposal.problem().label+" · "+proposal.solution().label+" · X "+b.x(proposal.location())+" / Z "+b.z(proposal.location()),12,85+row*23,width-24,()->{
                opt.select(proposal);minecraft.gui.setScreen(new ProposalDetailScreen(this,map,proposal));
            }).active=!opt.busy();
        }
        int bw=(width-42)/4;
        button("Mapa",12,height-28,bw,this::onClose);
        button("Pravidla",18+bw,height-28,bw,()->minecraft.gui.setScreen(new OptimizationRulesScreen(this)));
        button("Jednosměrky",24+2*bw,height-28,bw,()->minecraft.gui.setScreen(new TrafficAnnotationScreen(this,map.selectedIndex())));
        button("Zrušit výpočet",30+3*bw,height-28,bw,opt::cancel).active=opt.busy();
        button("<",width-92,60,34,()->{page--;rebuildWidgets();}).active=page>0;
        button(">",width-52,60,34,()->{page++;rebuildWidgets();}).active=(page+1)*rows()<list.size();
    }
    @Override public void tick(){if(lastReport!=app.optimization.report||wasBusy!=app.optimization.busy())rebuildWidgets();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);var opt=app.optimization;
        text(g,"Návrhy: "+proposals().size()+" · šířka ≥ "+opt.rules.minimumRoadWidth()+" b · objížďka > "+opt.rules.detourRatio()+"×",12,65,width-112,ACCENT);
        if(opt.report!=null&&proposals().isEmpty())text(g,"Pro zvolený filtr nebyl nalezen problém. Výsledek závisí na datech.",12,91,width-24,MUTED);
        text(g,opt.status,12,height-62,width-24,ACCENT);
        text(g,"Návrhy jsou pouze k posouzení. Žádné automatické bourání ani stavění.",12,height-47,width-24,MUTED);
    }
    @Override public void onClose(){minecraft.gui.setScreen(map);}
}
