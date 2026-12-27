package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.PlanningSettings;
import cz.dejvax.cityplanner.optimization.*;
import java.util.concurrent.*;

public final class OptimizationController {
    private static final ExecutorService WORKER=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"City Planner optimization");t.setDaemon(true);return t;});
    private record Result(CityOptimizer.Report report,CityProposal.Preview preview) {}
    private Survey source;
    private int revision=-1;
    private PlanningSettings planningSettings;
    private Future<Result> task;
    public OptimizationRules rules=OptimizationRules.defaults();
    public CityOptimizer.Report report;
    public CityProposal.Preview preview;
    public boolean after,visible;
    public String status="Dokonči průzkum pro analýzu města.";
    public void tick(ScanJob job,PlanningSettings settings) {
        Survey survey=job==null?null:job.survey;
        if(source!=survey||(survey!=null&&survey.revision!=revision)||!settings.equals(planningSettings)) {
            cancel();source=survey;revision=survey==null?-1:survey.revision;planningSettings=settings;
            report=null;preview=null;visible=after=false;
            if(job!=null&&job.state()==ScanJob.State.COMPLETE)analyze();
        }
        if(task!=null&&task.isDone()) {
            try {
                var result=task.get();if(result.report!=null){report=result.report;status="Analýza hotová · "+report.proposals().size()+" návrhů k posouzení.";}
                if(result.preview!=null){preview=result.preview;status=preview.feasible()?"Náhled připraven. Svět zůstává beze změn.":"Návrh je blokovaný nebo vyžaduje dopracování. Viz detail.";}
            }catch(CancellationException ignored){status="Analýza zrušena.";}
            catch(InterruptedException e){Thread.currentThread().interrupt();status="Analýza přerušena.";}
            catch(ExecutionException e){status="Chyba analýzy: "+e.getCause().getMessage();}
            task=null;
        }
    }
    public boolean busy(){return task!=null;}
    public boolean current(Survey survey){return source==survey&&survey!=null&&survey.revision==revision;}
    public void cancel(){if(task!=null){task.cancel(true);task=null;status="Výpočet zrušen.";}}
    public void configure(OptimizationRules value){cancel();rules=value;report=null;preview=null;visible=false;analyze();}
    public void analyze(){
        if(source==null||busy())return;Survey snapshot=source.snapshot();var config=rules;status="Analyzuji existující město…";
        task=WORKER.submit(()->new Result(new CityOptimizer(snapshot,config).analyze(),null));
    }
    public void select(CityProposal proposal){
        if(source==null)return;
        if(source.revision!=revision){tick(CityPlannerClient.INSTANCE.job,CityPlannerClient.INSTANCE.planning.settings);status="Průzkum se změnil. Počkej na novou analýzu.";return;}
        cancel();preview=null;visible=true;after=false;
        Survey snapshot=source.snapshot();var config=rules;var roadConfig=planningSettings;status="Prověřuji řešení a dopad…";
        task=WORKER.submit(()->new Result(null,CityOptimizer.preview(snapshot,proposal,config,roadConfig)));
    }
}
