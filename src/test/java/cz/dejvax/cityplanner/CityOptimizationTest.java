package cz.dejvax.cityplanner;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.optimization.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class CityOptimizationTest {
    @TempDir Path temp;
    private static Survey flat(int w,int d){var s=new Survey(new ScanBounds(0,0,w-1,d-1,0,100),"city");Arrays.fill(s.categories,(byte)Category.LAND.ordinal());Arrays.fill(s.heights,(short)64);s.visited=s.bounds.size();return s;}
    private static void rect(Survey s,int x1,int z1,int x2,int z2,Category c){for(int z=z1;z<=z2;z++)for(int x=x1;x<=x2;x++)s.categories[z*s.bounds.width()+x]=(byte)c.ordinal();}
    private static CityOptimizer.Report analyze(Survey s){return new CityOptimizer(s.snapshot(),OptimizationRules.defaults()).analyze();}
    private static CityProposal find(CityOptimizer.Report r,CityProposal.Problem type){return r.proposals().stream().filter(p->p.problem()==type).findFirst().orElseThrow(()->new AssertionError("Missing "+type+": "+r.proposals().stream().map(CityProposal::problem).toList()));}
    @Test void disconnectedNetworksHaveConcreteReasonAndRoutedSolution(){
        var s=flat(40,25);rect(s,3,7,12,9,Category.ROAD);rect(s,25,7,35,9,Category.ROAD);
        var p=find(analyze(s),CityProposal.Problem.MISSING_LINK);assertFalse(p.reason().isBlank());assertFalse(p.changes().isEmpty());
        var preview=CityOptimizer.preview(s.snapshot(),p,OptimizationRules.defaults(),new PlanningSettings(25,1,true,false,true,PlanningSettings.Alignment.NATURAL));
        assertTrue(preview.feasible(),preview.limitation());assertTrue(preview.impact().changedSurface()>0);assertTrue(preview.afterDistance()>0);
    }
    @Test void wideningUsesUserMinimumAndReportsProtectedBuildings(){
        var s=flat(30,25);rect(s,4,12,25,12,Category.ROAD);rect(s,12,11,13,11,Category.BUILDING);s.protectedLand.set(11*30+12);
        assertTrue(analyze(s).proposals().stream().noneMatch(p->p.problem()==CityProposal.Problem.NARROW_ROAD),"A colliding widening is omitted from automatic recommendations");
        var p=new CityProposal(0,CityProposal.Problem.NARROW_ROAD,CityProposal.Solution.WIDEN,12*30+4,12*30+4,12*30+4,"Manual corridor review",List.of(),java.util.stream.IntStream.rangeClosed(4,25).map(x->12*30+x).boxed().toList(),(byte)0,0,0);
        var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());
        assertEquals(CityProposal.Solution.WIDEN,p.solution());assertFalse(preview.feasible());assertTrue(preview.impact().buildings()>0);assertTrue(preview.impact().protectedCells()>0);
        var loose=new OptimizationRules(1,1.8,32,12,24,8);
        assertTrue(new CityOptimizer(s,loose).analyze().proposals().stream().noneMatch(v->v.problem()==CityProposal.Problem.NARROW_ROAD));
    }
    @Test void gapsInSidewalksAreNotReportedAsContinuousWalkways(){
        var s=flat(35,25);rect(s,4,12,12,12,Category.SIDEWALK);rect(s,17,12,28,12,Category.SIDEWALK);
        var p=find(analyze(s),CityProposal.Problem.SIDEWALK_GAP);var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());
        assertTrue(preview.feasible());assertTrue(preview.changes().stream().allMatch(c->c.category()==Category.SIDEWALK));
        rect(s,13,12,16,12,Category.SIDEWALK);
        assertTrue(analyze(s).proposals().stream().noneMatch(v->v.problem()==CityProposal.Problem.SIDEWALK_GAP));
    }
    @Test void buildingNeedsRecognizedPathRatherThanJustNearbyBareLand(){
        var s=flat(40,30);rect(s,3,4,35,6,Category.ROAD);rect(s,18,14,21,17,Category.BUILDING);
        var p=find(analyze(s),CityProposal.Problem.ISOLATED_BUILDING);assertEquals(CityProposal.Solution.ACCESS,p.solution());
        var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());assertTrue(preview.feasible(),preview.limitation());
        rect(s,19,7,19,13,Category.SIDEWALK);
        assertTrue(analyze(s).proposals().stream().noneMatch(v->v.problem()==CityProposal.Problem.ISOLATED_BUILDING));
    }
    @Test void unusedLandDoesNotInventParkingDemand(){
        var s=flat(35,30);rect(s,2,3,30,5,Category.ROAD);
        assertTrue(RoadNetwork.analyze(s).plots().isEmpty());
        assertTrue(analyze(s).proposals().stream().noneMatch(v->v.problem()==CityProposal.Problem.UNUSED_LAND));
        s.protectedLand.set(0,s.bounds.size());assertTrue(analyze(s).proposals().stream().noneMatch(v->v.problem()==CityProposal.Problem.UNUSED_LAND));
    }
    @Test void crowdedTJunctionAndVerticalBrokenTieInAreFound(){
        var s=flat(32,28);rect(s,4,14,28,14,Category.ROAD);rect(s,15,4,15,14,Category.ROAD);
        var p=find(analyze(s),CityProposal.Problem.JUNCTION);assertEquals(CityProposal.Solution.JUNCTION,p.solution());
        var broken=flat(24,18);rect(broken,3,8,19,8,Category.ROAD);
        for(int x=12;x<=19;x++)broken.heights[8*24+x]=68;
        assertTrue(find(analyze(broken),CityProposal.Problem.POOR_CONNECTION).reason().contains("výškově"));
    }
    @Test void longLoopHasSampledDetourAndMeasuredExistingDistance(){
        var s=flat(40,35);rect(s,5,5,5,28,Category.ROAD);rect(s,5,28,30,28,Category.ROAD);rect(s,30,5,30,28,Category.ROAD);rect(s,5,5,30,5,Category.ROAD);
        // A missing cross-link across a long rectangle makes intermediate rows unnecessarily far apart.
        var p=find(analyze(s),CityProposal.Problem.DETOUR);
        assertTrue(p.beforeDistance()>p.directDistance()*1.8);
        var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),new PlanningSettings(25,1,true,false,true,PlanningSettings.Alignment.NATURAL));
        assertTrue(preview.feasible());assertTrue(preview.afterDistance()<p.beforeDistance());
    }
    @Test void oneWaySuggestionsRequireAnnotationAndShowActualReversal(){
        var s=flat(32,18);rect(s,4,8,27,8,Category.ROAD);
        assertTrue(analyze(s).proposals().stream().noneMatch(p->p.problem()==CityProposal.Problem.ONE_WAY));
        assertEquals(24,s.annotateTraffic(4,8,27,8,(byte)1));var p=find(analyze(s),CityProposal.Problem.ONE_WAY);
        assertEquals(CityProposal.Solution.REVERSE_ONE_WAY,p.solution());assertFalse(Double.isFinite(p.beforeDistance()));
        var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());
        assertTrue(preview.feasible());assertTrue(preview.afterDistance()>0);assertTrue(preview.changes().stream().allMatch(c->c.direction()==3));
        assertTrue(preview.limitation().contains("opačný směr"));assertEquals(1,s.roadDirections[8*32+4]);
    }
    @Test void previewAndAnalysisNeverMutateSurvey(){
        var s=flat(30,24);rect(s,4,12,25,12,Category.ROAD);var before=s.snapshot();
        var report=analyze(s);for(var proposal:report.proposals())CityOptimizer.preview(s,proposal,OptimizationRules.defaults(),PlanningSettings.defaults());
        assertArrayEquals(before.categories,s.categories);assertArrayEquals(before.heights,s.heights);assertArrayEquals(before.overrides,s.overrides);assertArrayEquals(before.roadDirections,s.roadDirections);assertEquals(before.protectedLand,s.protectedLand);assertEquals(before.revision,s.revision);
    }
    @Test void barriersAreExplainedRatherThanSilentlyCrossed(){
        var s=flat(40,25);rect(s,3,7,12,9,Category.ROAD);rect(s,25,7,35,9,Category.ROAD);rect(s,19,0,21,24,Category.UNKNOWN);
        var proposal=new CityProposal(0,CityProposal.Problem.MISSING_LINK,CityProposal.Solution.CONNECTOR,8*40+12,8*40+12,8*40+25,"test",List.of("join"),List.of(),(byte)0,Double.POSITIVE_INFINITY,13);
        var preview=CityOptimizer.preview(s,proposal,OptimizationRules.defaults(),PlanningSettings.defaults());assertFalse(preview.feasible());assertTrue(preview.changes().isEmpty());assertFalse(preview.limitation().isBlank());
    }
    @Test void trafficFormatV3RoundTripAndLegacyV2StillLoad()throws Exception{
        var s=flat(12,12);rect(s,2,5,9,5,Category.ROAD);s.annotateTraffic(2,5,9,5,(byte)4);s.protectedLand.set(4);
        var store=new SurveyStore(temp,"city");var path=store.save(s);var restored=store.load(path,"city");assertArrayEquals(s.roadDirections,restored.roadDirections);assertTrue(restored.protectedLand.get(4));
        byte[] raw;try(var in=new GZIPInputStream(Files.newInputStream(path))){raw=in.readAllBytes();}raw[7]=2;
        try(var out=new GZIPOutputStream(Files.newOutputStream(path))){out.write(raw,0,raw.length-4-s.bounds.size());}
        restored=store.load(path,"city");assertTrue(restored.protectedLand.get(4));assertEquals(0,restored.roadDirections[5*12+2]);
    }
    @Test void malformedDirectionAndInvalidRulesAreRejected()throws Exception{
        assertThrows(IllegalArgumentException.class,()->new OptimizationRules(4,1.8,32,12,24,8));
        assertThrows(IllegalArgumentException.class,()->new OptimizationRules(5,Double.NaN,32,12,24,8));
        var s=flat(8,8);assertThrows(IllegalArgumentException.class,()->s.annotateTraffic(-1,0,5,5,(byte)1));
        var store=new SurveyStore(temp,"city");var path=store.save(s);byte[] raw;
        try(var in=new GZIPInputStream(Files.newInputStream(path))){raw=in.readAllBytes();}raw[raw.length-1]=5;
        try(var out=new GZIPOutputStream(Files.newOutputStream(path))){out.write(raw);}assertThrows(java.io.IOException.class,()->store.load(path,"city"));
    }
    @Test void reportExportContainsReasonImpactAndBeforeAfterWithoutChangingWorld()throws Exception{
        var s=flat(30,24);rect(s,4,12,25,12,Category.ROAD);var p=find(analyze(s),CityProposal.Problem.NARROW_ROAD);
        var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());var path=new SurveyStore(temp,"city").exportProposal(s,preview);String text=Files.readString(path);
        assertTrue(text.contains(p.reason()));assertTrue(text.contains("| Před | Po |"));assertTrue(text.contains("není souhlasem s demolicí"));
    }
    @Test void cancellationAndNoRoadWorldRemainWellDefined(){
        var s=flat(24,24);assertEquals(0,analyze(s).roadComponents());
        Thread.currentThread().interrupt();try{assertThrows(CancellationException.class,()->new CityOptimizer(s,OptimizationRules.defaults()));}finally{Thread.interrupted();}
    }
    @Test void trafficAnnotationsAreIndependentAndRemovedWhenRoadIsReclassified(){
        var s=flat(12,12);rect(s,2,5,9,5,Category.ROAD);s.annotateTraffic(2,5,9,5,(byte)1);var copy=s.snapshot();
        s.correctRegion(5*12+4,Category.FOREST);assertEquals(0,s.roadDirections[5*12+4]);assertEquals(1,copy.roadDirections[5*12+4]);
        assertEquals(1,s.roadDirections[5*12+3]);
    }
    @Test void optimizerIsBoundedOnMaximumSurvey(){
        var s=flat(512,512);rect(s,4,10,507,12,Category.ROAD);rect(s,4,400,507,402,Category.ROAD);
        var report=analyze(s);assertTrue(report.proposals().size()<=CityProposal.Problem.values().length*8);
        assertTrue(report.proposals().stream().allMatch(p->p.location()>=0&&p.location()<s.bounds.size()));
    }
}
