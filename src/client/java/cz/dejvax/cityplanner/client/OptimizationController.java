package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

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
    public String status=Texts.get("cityplanner.legacy.056");
    public void tick(ScanJob job,PlanningSettings settings) {
        Survey survey=job==null?null:job.survey;
        if(source!=survey||(survey!=null&&survey.revision!=revision)||!settings.equals(planningSettings)) {
            cancel();source=survey;revision=survey==null?-1:survey.revision;planningSettings=settings;
            report=null;preview=null;visible=after=false;
            if(job!=null&&job.state()==ScanJob.State.COMPLETE)analyze();
        }
        if(task!=null&&task.isDone()) {
            try {
                var result=task.get();if(result.report!=null){report=result.report;status=Texts.get("cityplanner.legacy.058")+report.proposals().size()+Texts.get("cityplanner.legacy.059");}
                if(result.preview!=null){preview=result.preview;status=preview.feasible()?Texts.get("cityplanner.legacy.061"):Texts.get("cityplanner.legacy.062");}
            }catch(CancellationException ignored){status=Texts.get("cityplanner.legacy.063");}
            catch(InterruptedException e){Thread.currentThread().interrupt();status=Texts.get("cityplanner.legacy.064");}
            catch(ExecutionException e){status=Texts.get("cityplanner.legacy.065")+e.getCause().getMessage();}
            task=null;
        }
    }
    public boolean busy(){return task!=null;}
    public boolean current(Survey survey){return source==survey&&survey!=null&&survey.revision==revision;}
    public void cancel(){if(task!=null){task.cancel(true);task=null;status=Texts.get("cityplanner.legacy.066");}}
    public void configure(OptimizationRules value){cancel();rules=value;report=null;preview=null;visible=false;analyze();}
    public void analyze(){
        if(source==null||busy())return;Survey snapshot=source.snapshot();var config=rules;status=Texts.get("cityplanner.legacy.067");
        task=WORKER.submit(()->new Result(new CityOptimizer(snapshot,config).analyze(),null));
    }
    public void select(CityProposal proposal){
        if(source==null)return;
        if(source.revision!=revision){tick(CityPlannerClient.INSTANCE.job,CityPlannerClient.INSTANCE.planning.settings);status=Texts.get("cityplanner.legacy.068");return;}
        cancel();preview=null;visible=true;after=false;
        Survey snapshot=source.snapshot();var config=rules;var roadConfig=planningSettings;status=Texts.get("cityplanner.legacy.069");
        task=WORKER.submit(()->new Result(null,CityOptimizer.preview(snapshot,proposal,config,roadConfig)));
    }
}
