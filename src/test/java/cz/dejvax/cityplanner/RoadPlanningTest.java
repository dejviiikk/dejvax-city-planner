package cz.dejvax.cityplanner;

import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class RoadPlanningTest {
    @TempDir Path temp;
    private static Survey flat(int w, int d) {
        var s = new Survey(new ScanBounds(-20,-20,w-21,d-21,0,100), "test");
        Arrays.fill(s.categories, (byte)Category.LAND.ordinal()); Arrays.fill(s.heights, (short)10); s.visited = s.bounds.size(); return s;
    }
    private static void cell(Survey s, int x, int z, Category category) { s.categories[z*s.bounds.width()+x] = (byte)category.ordinal(); }
    private static RoadPlan plan(Survey s, PlanningSettings config, int x1, int z1, int x2, int z2) {
        return new RoadPlanner(s.snapshot(),config).plan(z1*s.bounds.width()+x1,z2*s.bounds.width()+x2,p -> {});
    }
    private static PlanningSettings settings(double slope, int width, boolean buildings, boolean bridges, boolean forest) {
        return new PlanningSettings(slope,width,buildings,bridges,forest,PlanningSettings.Alignment.NATURAL);
    }
    private static int index(Survey s, RoadPlan.Point p) { return (p.z()-s.bounds.minZ())*s.bounds.width()+p.x()-s.bounds.minX(); }
    @Test void flatShortestIsStraightAndThreeVariantsAreGenerated() {
        var s=flat(32,24); var result=plan(s,settings(25,3,true,false,true),3,12,28,12);
        assertEquals(3,result.variants().size());
        for (var v:result.variants()) { assertTrue(v.found(),v.failure()); assertEquals(25,v.metrics().length(),1e-5); assertEquals(0,v.metrics().maxSlopePercent()); assertEquals(0,v.metrics().earthwork()); }
        assertEquals(-17,result.variants().getFirst().points().getFirst().x());
        assertEquals(8,result.variants().getFirst().points().getLast().x());
    }
    @Test void buildingFriendlyDetoursWhenShortestWouldCrossBuilding() {
        var s=flat(35,25);
        for(int z=10;z<=14;z++) for(int x=14;x<=20;x++) cell(s,x,z,Category.BUILDING);
        var result=plan(s,settings(25,1,false,false,false),3,12,31,12);
        var shortest=result.variants().get(0); var respectful=result.variants().get(2);
        assertTrue(shortest.found()); assertTrue(respectful.found());
        assertTrue(shortest.metrics().buildingCells()>0); assertEquals(0,respectful.metrics().buildingCells());
        assertTrue(respectful.metrics().length()>shortest.metrics().length());
    }
    @Test void avoidanceChecksFullWidthAndBothDiagonalCorners() {
        var s=flat(24,18);
        for(int z=0;z<18;z++) if(z!=9) cell(s,12,z,Category.BUILDING);
        assertTrue(plan(s,settings(25,1,true,false,false),3,9,20,9).variants().getFirst().found());
        assertFalse(plan(s,settings(25,3,true,false,false),3,9,20,9).variants().getFirst().found());
        var tiny=flat(2,2); cell(tiny,1,0,Category.BUILDING); cell(tiny,0,1,Category.BUILDING);
        assertFalse(plan(tiny,settings(25,1,true,false,false),0,0,1,1).variants().getFirst().found());
    }
    @Test void bridgesAndForestProtectionAreHardConstraints() {
        var s=flat(24,16);
        for(int z=0;z<16;z++) cell(s,12,z,Category.WATER);
        assertFalse(plan(s,settings(25,3,true,false,true),3,8,20,8).variants().getFirst().found());
        var bridge=plan(s,settings(25,3,true,true,true),3,8,20,8).variants().getFirst();
        assertTrue(bridge.found()); assertTrue(bridge.metrics().waterCells()>0);
        for(int z=0;z<16;z++) cell(s,12,z,Category.FOREST);
        assertFalse(plan(s,settings(25,1,true,true,true),3,8,20,8).variants().getFirst().found());
        assertTrue(plan(s,settings(25,1,true,true,false),3,8,20,8).variants().getFirst().metrics().forestCells()>0);
    }
    @Test void protectedLandAndUnknownDataCannotBeCrossedEvenWithAllOtherProtectionsOff() {
        var s=flat(24,16);
        for(int z=0;z<16;z++) s.protectedLand.set(z*24+12);
        assertFalse(plan(s,settings(100,1,false,true,false),3,8,20,8).variants().getFirst().found());
        s.protectedLand.clear(); for(int z=0;z<16;z++) cell(s,12,z,Category.UNKNOWN);
        assertFalse(plan(s,settings(100,1,false,true,false),3,8,20,8).variants().getFirst().found());
    }
    @Test void slopeEnforcedAndGentleRampCanSpanFourBlocks() {
        var s=flat(24,16);
        for(int z=0;z<16;z++) for(int x=12;x<24;x++) s.heights[z*24+x]=11;
        assertFalse(plan(s,settings(0,1,true,false,false),3,8,20,8).variants().getFirst().found());
        var result=plan(s,settings(25,1,true,false,false),3,8,20,8);
        for(var v:result.variants()) { assertTrue(v.found()); assertTrue(v.metrics().maxSlopePercent()<=25+1e-6); }
        assertTrue(result.variants().getFirst().points().stream().anyMatch(p -> p.y()!=Math.rint(p.y())));
    }
    @Test void terrainObjectivePrefersLessCutAndFill() {
        var s=flat(32,25);
        // A narrow ridge can be graded through, or avoided around its ends.
        for(int z=9;z<=15;z++) s.heights[z*32+16]=12;
        var result=plan(s,settings(25,1,true,false,false),3,12,28,12);
        var shortRoute=result.variants().get(0); var gentle=result.variants().get(1);
        assertTrue(shortRoute.found()); assertTrue(gentle.found());
        assertTrue(gentle.metrics().earthwork()<shortRoute.metrics().earthwork());
        assertTrue(gentle.metrics().length()>shortRoute.metrics().length());
    }
    @Test void thinnedWideRoadHasRealEndsAndSeparateComponentsHaveConnectionTips() {
        var s=flat(50,30);
        for(int z=6;z<=8;z++) for(int x=4;x<=20;x++) cell(s,x,z,Category.ROAD);
        for(int z=20;z<=22;z++) for(int x=29;x<=45;x++) cell(s,x,z,Category.ROAD);
        var network=RoadNetwork.analyze(s);
        assertEquals(2,network.components().size()); assertEquals(4,network.deadEnds().size());
        assertTrue(network.boundaryEnds().isEmpty()); assertTrue(network.plots().isEmpty(),"Open terrain reaching the survey edge is not a verified parcel");
        assertTrue(network.suggestions().stream().anyMatch(c -> c.reason().contains("oddělených")));
    }
    @Test void isolatedBuildingsAndRoadAtSurveyBoundaryAreReportedSeparately() {
        var s=flat(50,30);
        for(int x=0;x<=10;x++) cell(s,x,5,Category.ROAD);
        for(int z=20;z<23;z++) for(int x=40;x<43;x++) cell(s,x,z,Category.BUILDING);
        var network=RoadNetwork.analyze(s);
        assertEquals(1,network.boundaryEnds().size()); assertEquals(1,network.deadEnds().size());
        assertEquals(1,network.isolatedBuildings().size());
    }
    @Test void protectionsRoundTripAndLegacySurveysLoad() throws Exception {
        var s=flat(8,8); s.protectedLand.set(9); var snapshot=s.snapshot();
        var store=new SurveyStore(temp,"test"); var path=store.save(s);
        assertTrue(store.load(path,"test").protectedLand.get(9)); s.protectedLand.clear(); assertTrue(snapshot.protectedLand.get(9));
        byte[] raw; try(var in=new GZIPInputStream(Files.newInputStream(path))) { raw=in.readAllBytes(); }
        // v1 is identical up to the end of the chunk list, with no trailing protection mask.
        raw[7]=1; int maskBytes=snapshot.protectedLand.toByteArray().length;
        try(var out=new GZIPOutputStream(Files.newOutputStream(path))) { out.write(raw,0,raw.length-4-maskBytes-4-s.bounds.size()); }
        assertTrue(store.load(path,"test").protectedLand.isEmpty());
    }
    @Test void cancellationIsCooperativeAndInvalidSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class,()->settings(Double.NaN,3,true,false,true));
        assertThrows(IllegalArgumentException.class,()->settings(25,4,true,false,true));
        var s=flat(16,16); Thread.currentThread().interrupt();
        try { assertThrows(CancellationException.class,()->RoadNetwork.analyze(s)); assertThrows(CancellationException.class,()->new RoadPlanner(s,PlanningSettings.defaults())); }
        finally { Thread.interrupted(); }
    }
    @Test void noSolutionAndInvalidEndpointsHaveExplicitReasons() {
        var s=flat(8,8); var planner=new RoadPlanner(s,settings(25,3,true,false,true));
        assertFalse(planner.plan(-1,4,p->{}).variants().getFirst().failure().isBlank());
        assertFalse(planner.plan(0,20,p->{}).variants().getFirst().failure().isBlank());
    }
    @Test void maximumSurveyAndWideCorridorHaveDeterministicResults() {
        var s=flat(512,512);
        var result=plan(s,settings(25,3,true,false,true),8,8,503,503);
        assertTrue(result.variants().stream().allMatch(RoadPlan.Variant::found));
        assertEquals(495*Math.sqrt(2),result.variants().getFirst().metrics().length(),1e-3);
        for(var v:result.variants()) for(var p:v.points()) {
            int i=index(s,p); assertFalse(s.protectedLand.get(i)); assertTrue(i>=0 && i<s.bounds.size());
        }
    }
    @Test void largeBuildingTouchingRoadIsNotMisclassifiedAsIsolated() {
        var s=flat(50,30);
        for(int x=0;x<50;x++) cell(s,x,3,Category.ROAD);
        for(int z=4;z<28;z++) for(int x=12;x<18;x++) cell(s,x,z,Category.BUILDING);
        assertTrue(RoadNetwork.analyze(s).isolatedBuildings().isEmpty());
    }
    @Test void curvedAndStraightPreferencesBothRespectProtectedCorridors() {
        var s=flat(32,32);
        for(int z=0;z<25;z++) s.protectedLand.set(z*32+16);
        for(var alignment:PlanningSettings.Alignment.values()) {
            var result=plan(s,new PlanningSettings(25,3,true,false,true,alignment),4,5,27,5);
            for(var variant:result.variants()) {
                assertTrue(variant.found());
                for(var p:variant.points()) {
                    int x=p.x()-s.bounds.minX(), z=p.z()-s.bounds.minZ();
                    for(int dz=-1;dz<=1;dz++) for(int dx=-1;dx<=1;dx++) assertFalse(s.protectedLand.get((z+dz)*32+x+dx));
                }
            }
        }
    }
}
