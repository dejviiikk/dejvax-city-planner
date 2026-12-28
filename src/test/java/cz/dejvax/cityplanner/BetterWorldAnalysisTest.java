package cz.dejvax.cityplanner;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.optimization.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiFunction;
import static org.junit.jupiter.api.Assertions.*;

/** World-shaped fixtures exercise the complete scan/context/regions/network/recommendation pipeline. */
class BetterWorldAnalysisTest {
    @TempDir Path temp;
    private static BlockSample block(String name) {
        return new BlockSample("minecraft:"+name,false,name.endsWith("leaves"),false,name.equals("water"),false);
    }
    private static Survey scan(int w,int d,BiFunction<Integer,Integer,String> surface) {
        Survey s=new Survey(new ScanBounds(0,0,w-1,d-1,0,4),"regression");
        ScanJob job=new ScanJob(s,new WorldReader(){
            public boolean isChunkLoaded(int x,int z){return true;}
            public BlockSample block(int x,int y,int z){
                String material=surface.apply(x,z);
                if(material.equals("bricks")&&y<=3)return BetterWorldAnalysisTest.block(material);
                return y==0?BetterWorldAnalysisTest.block(material):BlockSample.AIR;
            }
        });
        ScannerTest.finish(job);return s;
    }
    private static Survey flat(int w,int d){
        Survey s=new Survey(new ScanBounds(0,0,w-1,d-1,0,100),"regression");
        Arrays.fill(s.categories,(byte)Category.LAND.ordinal());Arrays.fill(s.heights,(short)64);
        Arrays.fill(s.surface,"minecraft:grass_block");return s;
    }
    private static void rect(Survey s,int x1,int z1,int x2,int z2,Category c){
        for(int z=z1;z<=z2;z++)for(int x=x1;x<=x2;x++)s.categories[z*s.bounds.width()+x]=(byte)c.ordinal();
    }
    private static CityOptimizer.Report analyze(Survey s){return new CityOptimizer(s.snapshot(),OptimizationRules.defaults()).analyze();}

    @Test void wideMarkedRoadIsOneCarriagewayWithoutParkingOrArtificialImprovements(){
        Survey s=scan(96,64,(x,z)->x>=4&&x<=90&&z>=24&&z<=32
                ?z==28&&x%8<3?"white_concrete":"black_concrete":"grass_block");
        assertEquals(1,s.objects.stream().filter(r->r.category()==Category.ROAD).count());
        assertEquals(0,s.objects.stream().filter(r->r.category()==Category.PARKING).count());
        RoadNetwork n=RoadNetwork.analyze(s);
        assertEquals(1,n.components().size());assertEquals(2,n.deadEnds().size());
        assertTrue(n.plots().isEmpty());assertTrue(n.suggestions().isEmpty());assertTrue(analyze(s).proposals().isEmpty());
    }
    @Test void repeatedStallMarkingsAndCompactGeometryFormOneParkingObject(){
        Survey s=scan(48,48,(x,z)->x>=12&&x<=28&&z>=12&&z<=28
                ?x%4==0&&z%4==0?"white_concrete":"black_concrete":"grass_block");
        assertEquals(Category.PARKING,s.category(20*48+20));
        assertEquals(1,s.objects.stream().filter(r->r.category()==Category.PARKING).count());
        assertTrue(analyze(s).proposals().isEmpty());
    }
    @Test void forestAndScatteredClearingAreNotDevelopmentParcels(){
        Survey s=scan(64,64,(x,z)->x%9==0&&z%9==0?"grass_block":"oak_leaves");
        assertTrue(RoadNetwork.analyze(s).plots().isEmpty());assertTrue(analyze(s).proposals().isEmpty());
        assertEquals(1,s.objects.size());
    }
    @Test void singleColumnsAndRoadFragmentsDoNotBecomeCityObjects(){
        Survey s=scan(64,64,(x,z)->x%6==0&&z%6==0?(x%12==0?"bricks":"black_concrete"):"grass_block");
        assertTrue(s.objects.stream().noneMatch(r->r.category()==Category.BUILDING||r.category()==Category.ROAD));
        assertTrue(analyze(s).proposals().isEmpty());assertTrue(s.objects.size()<=2);
    }
    @Test void coherentBuildingAndAdjacentPavedAccessRemainDistinctFromRoad(){
        Survey s=scan(64,64,(x,z)->x>=28&&x<=35&&z>=24&&z<=31?"bricks"
                :z==27&&x>=10&&x<=27?"black_concrete"
                :x>=7&&x<=11&&z>=8&&z<=50?"black_concrete":"grass_block");
        assertEquals(1,s.objects.stream().filter(r->r.category()==Category.BUILDING).count());
        assertEquals(Category.DRIVEWAY,s.category(27*64+26));
        assertTrue(analyze(s).proposals().stream().noneMatch(p->p.problem()==CityProposal.Problem.ISOLATED_BUILDING));
        assertEquals(Category.DRIVEWAY,s.category(27*64+18));
        assertTrue(analyze(s).proposals().stream().noneMatch(p->p.problem()==CityProposal.Problem.NARROW_ROAD));
        assertTrue(RoadNetwork.analyze(s).isolatedBuildings().isEmpty());
    }
    @Test void parkingAttachedToAThroughRoadDoesNotTurnTheRoadIntoParking(){
        Survey s=scan(96,64,(x,z)->x>=28&&x<=48&&z>=28&&z<=48
                ?x%4==0&&z%4==0?"white_concrete":"black_concrete"
                :x>=4&&x<=90&&z>=20&&z<=28?"black_concrete":"grass_block");
        assertEquals(Category.PARKING,s.category(38*96+38));assertEquals(Category.ROAD,s.category(24*96+70));
    }
    @Test void crosswalkStripesArePartOfTheRoadRatherThanParkingStalls(){
        Survey s=scan(96,64,(x,z)->x>=4&&x<=90&&z>=20&&z<=34
                ?x>=40&&x<=50&&x%2==0?"white_concrete":"black_concrete":"grass_block");
        assertEquals(Category.ROAD,s.category(27*96+45));
        assertTrue(s.objects.stream().noneMatch(r->r.category()==Category.PARKING));
    }
    @Test void pavementSlabsRequireAContinuousWalkwayBesideARoad(){
        Survey s=scan(64,48,(x,z)->x>=5&&x<=58&&z>=20&&z<=24?"black_concrete"
                :x>=5&&x<=58&&z==19?"stone_slab":x==30&&z==5?"stone_slab":"grass_block");
        assertEquals(Category.SIDEWALK,s.category(19*64+30));assertEquals(Category.OTHER,s.category(5*64+30));
        assertTrue(analyze(s).proposals().isEmpty());
    }
    @Test void fencedParcelIsProtectedEvenWithBuildingAndForestAvoidanceDisabled() throws Exception {
        Survey s=scan(48,48,(x,z)->((x==12||x==30)&&z>=12&&z<=30)||((z==12||z==30)&&x>=12&&x<=30)?"oak_fence":"grass_block");
        BitSet mask=SiteConstraints.protectedCells(s);assertTrue(mask.get(20*48+20));assertFalse(mask.get(5*48+5));
        assertTrue(s.protectedLand.isEmpty(),"Inference must not modify the owner's protection annotations");
        var loose=new PlanningSettings(100,1,false,true,false,PlanningSettings.Alignment.NATURAL);
        assertFalse(new RoadPlanner(s,loose).planVariant(20*48+5,20*48+20,RoadPlan.Objective.SHORTEST).found());
        assertTrue(RoadNetwork.analyze(s).plots().isEmpty());assertTrue(analyze(s).proposals().isEmpty());
        var store=new SurveyStore(temp,"regression");Survey loaded=store.load(store.save(s),"regression");
        assertTrue(SiteConstraints.protectedCells(loaded).get(20*48+20));
    }
    @Test void unknownInteriorDoesNotInventACompleteEnclosure(){
        Survey s=flat(32,32);rect(s,8,8,24,8,Category.FENCE);rect(s,8,24,24,24,Category.FENCE);
        rect(s,8,8,8,24,Category.FENCE);rect(s,24,8,24,24,Category.FENCE);
        s.categories[16*32+16]=(byte)Category.UNKNOWN.ordinal();s.heights[16*32+16]=Short.MIN_VALUE;
        assertFalse(SiteConstraints.protectedCells(s).get(15*32+15));assertTrue(SiteConstraints.protectedCells(s).get(8*32+8));
    }
    @Test void aRealEnclosedVacantLotIsInformationalWithoutInventingParkingDemand(){
        Survey s=flat(48,48);rect(s,10,10,30,12,Category.ROAD);rect(s,10,28,30,30,Category.ROAD);
        rect(s,10,10,12,30,Category.ROAD);rect(s,28,10,30,30,Category.ROAD);
        RoadNetwork n=RoadNetwork.analyze(s);assertEquals(1,n.plots().size());assertEquals(225,n.plots().getFirst().area());
        assertTrue(analyze(s).proposals().stream().noneMatch(p->p.problem()==CityProposal.Problem.UNUSED_LAND));
    }
    @Test void incompleteMapDoesNotProducePlotsOrConnectionsAcrossMissingChunks(){
        Survey s=flat(64,48);rect(s,4,20,60,26,Category.ROAD);
        for(int z=0;z<48;z++)for(int x=24;x<40;x++){
            int i=z*64+x;s.categories[i]=(byte)Category.UNKNOWN.ordinal();s.heights[i]=Short.MIN_VALUE;s.surface[i]="";
        }
        RoadNetwork n=RoadNetwork.analyze(s);assertTrue(n.plots().isEmpty());assertTrue(n.suggestions().isEmpty());
        assertTrue(n.boundaryEnds().size()>=2);assertTrue(analyze(s).proposals().isEmpty());
    }
    @Test void waterForestsAndSteepRidgesPreventAutomaticLinks(){
        for(Category obstacle:List.of(Category.WATER,Category.FOREST,Category.HILL)){
            Survey s=flat(64,48);rect(s,5,20,22,26,Category.ROAD);rect(s,40,20,58,26,Category.ROAD);
            rect(s,28,0,34,47,obstacle);if(obstacle==Category.HILL)for(int z=0;z<48;z++)for(int x=28;x<=34;x++)s.heights[z*64+x]=75;
            assertTrue(RoadNetwork.analyze(s).suggestions().isEmpty(),obstacle.toString());
            assertTrue(analyze(s).proposals().isEmpty(),obstacle.toString());
        }
    }
    @Test void networkBenefitOutranksShortConnectionToTinyPavingAndAllResultsHavePreviews(){
        Survey s=flat(96,64);rect(s,5,10,30,16,Category.ROAD);rect(s,48,10,88,16,Category.ROAD);
        rect(s,34,24,37,26,Category.ROAD);
        var report=analyze(s);assertFalse(report.proposals().isEmpty());assertTrue(report.proposals().size()<=5);
        CityProposal first=report.proposals().getFirst();assertEquals(CityProposal.Problem.MISSING_LINK,first.problem());
        assertTrue(first.from()/96<=16&&first.to()/96<=16,"Large public networks should rank above a closer paving fragment");
        for(var p:report.proposals()){
            assertFalse(p.reason().isBlank());var preview=CityOptimizer.preview(s,p,OptimizationRules.defaults(),PlanningSettings.defaults());
            assertTrue(preview.feasible());assertFalse(preview.changes().isEmpty());
        }
        for(int a=0;a<report.proposals().size();a++)for(int b=a+1;b<report.proposals().size();b++){
            var x=report.proposals().get(a);var y=report.proposals().get(b);
            if(x.solution().routed()&&y.solution().routed())assertFalse(RecommendationQuality.overlaps(s,x.from(),x.to(),y.from(),y.to()));
        }
    }
    @Test void naturalSurfaceAboveBuriedConstructionIsNotABuilding(){
        assertEquals(Category.LAND,Classifier.classify(block("grass_block"),false,true,false).category());
    }
    @Test void hollowBuildingHasAContinuousRoofFootprintWhileAFlatDeckIsNotABuilding(){
        Survey s=new Survey(new ScanBounds(0,0,47,47,0,5),"regression");
        ScanJob job=new ScanJob(s,new WorldReader(){
            public boolean isChunkLoaded(int x,int z){return true;}
            public BlockSample block(int x,int y,int z){
                if(x>=10&&x<=21&&z>=10&&z<=21){
                    if(y==4)return BetterWorldAnalysisTest.block("oak_planks");
                    if(y>=1&&y<4&&(x==10||x==21||z==10||z==21))return BetterWorldAnalysisTest.block("bricks");
                }
                if(y==0)return BetterWorldAnalysisTest.block(x>=30&&x<=40&&z>=30&&z<=40?"oak_planks":"grass_block");
                return BlockSample.AIR;
            }
        });
        ScannerTest.finish(job);
        assertEquals(Category.BUILDING,s.category(16*48+16));
        assertEquals(144,s.objects.stream().filter(r->r.category()==Category.BUILDING).findFirst().orElseThrow().area());
        assertNotEquals(Category.BUILDING,s.category(35*48+35));
    }
}
