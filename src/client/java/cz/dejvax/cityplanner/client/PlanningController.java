package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import java.util.concurrent.*;

/** All state mutations are client-thread-only. Workers receive an isolated survey and publish immutable results. */
public final class PlanningController {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> { var t = new Thread(r, "City Planner road planning"); t.setDaemon(true); return t; });
    private record Result(RoadNetwork network, RoadPlan plan) {}
    private Future<Result> task;
    private Survey source;
    private int revision = -1;
    public RoadNetwork network;
    public RoadPlan plan;
    public PlanningSettings settings = PlanningSettings.defaults();
    public int from = -1, to = -1, selectedVariant = -1;
    public final java.util.List<Integer> waypoints=new java.util.ArrayList<>();
    public String materialProfile="";
    public boolean worldPreview = true, mapPreview = true;
    public String status = Texts.get("cityplanner.legacy.057");
    private volatile int progress;
    private boolean analyzing;
    public void tick(ScanJob scan) {
        Survey survey = scan == null ? null : scan.survey;
        if (survey != source || (survey != null && survey.revision != revision)) {
            cancel(); source = survey; revision = survey == null ? -1 : survey.revision;
            network = null; plan = null; from = to = -1; selectedVariant = -1;
            waypoints.clear();
            RoadPreview.publish(null, -1, false);
            if (scan != null && scan.state() == ScanJob.State.COMPLETE) analyze();
        }
        if (task != null && task.isDone()) {
            try {
                Result result = task.get();
                if (result.network != null) { network = result.network; status = Texts.get("cityplanner.legacy.058") + network.components().size() + Texts.get("cityplanner.legacy.060"); }
                if (result.plan != null) {
                    plan = result.plan; selectedVariant = -1;
                    long found = plan.variants().stream().filter(RoadPlan.Variant::found).count();
                    status = Texts.get("cityplanner.legacy.070") + found + Texts.get("cityplanner.legacy.071");
                }
            } catch (CancellationException ignored) { status = Texts.get("cityplanner.legacy.072"); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); status = Texts.get("cityplanner.legacy.073"); }
            catch (ExecutionException e) { status = Texts.get("cityplanner.legacy.074") + e.getCause().getMessage(); }
            task = null;
        }
        RoadPreview.publish(plan, selectedVariant, worldPreview&&!CityPlannerClient.INSTANCE.optimization.visible);
    }
    public boolean busy() { return task != null; }
    public boolean current(Survey survey){return source==survey&&survey!=null&&survey.revision==revision;}
    public String progressText() { return !busy() ? status : analyzing ? Texts.get("cityplanner.legacy.075") : Texts.get("cityplanner.legacy.076") + progress + "/3"; }
    public void cancel() { if (task != null) { task.cancel(true); task = null; status = Texts.get("cityplanner.legacy.072"); } }
    public void analyze() {
        if (source == null || busy()) return;
        Survey snapshot = source.snapshot(); analyzing = true; progress = 0;
        task = WORKER.submit(() -> new Result(RoadNetwork.analyze(snapshot), null));
    }
    public void endpoints(int start, int end) {
        cancel(); from = start; to = end; plan = null; selectedVariant = -1;
        status = Texts.get("cityplanner.legacy.077");
    }
    public void configure(PlanningSettings value) {
        cancel(); settings = value; plan = null; status = Texts.get("cityplanner.legacy.078");
    }
    public void addWaypoint(int index){cancel();if(waypoints.size()>=16){status=Texts.get("cityplanner.legacy.079");return;}if(index<0||source==null||index>=source.bounds.size())return;waypoints.add(index);plan=null;status=Texts.get("cityplanner.legacy.080");}
    public void clearWaypoints(){cancel();waypoints.clear();plan=null;}
    public void calculate() {
        if (source == null || busy()) return;
        if (from < 0 || to < 0 || from == to) { status = Texts.get("cityplanner.legacy.081"); return; }
        Survey snapshot = source.snapshot(); PlanningSettings config = settings; int a = from, b = to;var via=java.util.List.copyOf(waypoints);
        analyzing = false; progress = 0; plan = null;
        task = WORKER.submit(() -> new Result(null, new RoadPlanner(snapshot, config).planVia(a, b,via, p -> progress = p)));
    }
}
