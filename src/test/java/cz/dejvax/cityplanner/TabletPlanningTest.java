package cz.dejvax.cityplanner;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.storage.*;
import com.google.gson.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TabletPlanningTest {
    @TempDir Path temp;
    private Survey survey(){var s=new Survey(new ScanBounds(-20,-20,19,19,0,100),"worldhash:minecraft:overworld");Arrays.fill(s.categories,(byte)Category.LAND.ordinal());Arrays.fill(s.heights,(short)64);s.visited=s.bounds.size();return s;}
    @Test void exactRoadBuilderAndRoadSignsPalettesHaveCorrectCategories(){
        var palette=BlockPalette.defaults();
        for(String shade:List.of("dark","standard","light"))for(String type:List.of("asphalt","white_marking","yellow_marking","stop_line","crosswalk","turn_arrow"))assertEquals(Category.ROAD,palette.explicit("dejvax_road_builder:"+type+"_"+shade));
        assertEquals(Category.SIDEWALK,palette.explicit("dejvax_road_builder:sidewalk_tiles"));
        assertEquals(Category.SIGN,palette.explicit("dejvaxroadsigns:stop"));assertEquals(Category.SIGN,palette.explicit("dejvaxroadsigns:custom_sign"));
        assertNull(palette.explicit("dejvaxroadsigns:sign_post"));assertNull(palette.explicit("dejvax_road_builder:road_editor"));
    }
    @Test void configurablePaletteReloadRejectsAmbiguousInvalidAndOversizedInput()throws Exception{
        Path file=temp.resolve("palette.json");var defaults=BlockPalette.load(file);assertEquals(defaults,BlockPalette.load(file));
        var custom=new BlockPalette(Set.of("example:road"),Set.of("example:walk"),Set.of("example:sign"));custom.save(file);assertEquals(custom,BlockPalette.load(file));
        assertThrows(IllegalArgumentException.class,()->new BlockPalette(Set.of("BAD ID"),Set.of(),Set.of()));
        assertThrows(IllegalArgumentException.class,()->new BlockPalette(Set.of("a:b"),Set.of("a:b"),Set.of()));
        Files.writeString(file,"{}");assertThrows(java.io.IOException.class,()->BlockPalette.load(file));
        Files.write(file,new byte[262145]);assertThrows(java.io.IOException.class,()->BlockPalette.load(file));
    }
    @Test void scanUsesSnapshotPaletteAndMissingChunkRemainsUnknown(){
        var s=new Survey(new ScanBounds(0,0,16,0,64,64),"world");var palette=new BlockPalette(Set.of("example:road"),Set.of(),Set.of());
        var job=new ScanJob(s,new WorldReader(){public boolean isChunkLoaded(int x,int z){return x==0;}public BlockSample block(int x,int y,int z){return new BlockSample("example:road",false,false,false,false,false);}},palette);
        for(int i=0;i<100&&job.active();i++)job.tick(100_000_000,1000);
        assertEquals(ScanJob.State.COMPLETE,job.state());assertEquals(Category.ROAD,s.category(0));assertEquals(Category.UNKNOWN,s.category(16));assertEquals(Short.MIN_VALUE,s.heights[16]);
    }
    @Test void viaPointsAreVisitedInOrderAndAllAlternativesKeepSlopeAndProtection(){
        var s=survey();int a=8*40+5,b=8*40+34,v1=28*40+10,v2=28*40+29;
        var planner=new RoadPlanner(s,PlanningSettings.defaults());var plan=planner.planVia(a,b,List.of(v1,v2),p->{});
        for(var variant:plan.variants()){
            assertTrue(variant.found(),variant.failure());var points=variant.points();
            int first=-1,second=-1;for(int i=0;i<points.size();i++){var p=points.get(i);if(p.x()==s.bounds.x(v1)&&p.z()==s.bounds.z(v1))first=i;if(p.x()==s.bounds.x(v2)&&p.z()==s.bounds.z(v2))second=i;}
            assertTrue(first>0&&second>first);assertTrue(variant.metrics().maxSlopePercent()<=25);assertTrue(variant.metrics().length()>29);
        }
        s.protectedLand.set(v1);assertTrue(new RoadPlanner(s,PlanningSettings.defaults()).planVia(a,b,List.of(v1),p->{}).variants().stream().noneMatch(RoadPlan.Variant::found));
    }
    @Test void approvedJsonIsVersionedReadOnlyDimensionScopedAndExportedExactly()throws Exception{
        var s=survey();var plan=new RoadPlanner(s,PlanningSettings.defaults()).planVia(8*40+5,8*40+34,List.of(28*40+20),p->{});
        var archive=new PlanArchive(temp.resolve("approved"),s.worldKey);Path saved=archive.approveRoad(s,plan,0,List.of(28*40+20),"dejvax_road_builder:asphalt_dark");
        var json=archive.read(saved);assertEquals(1,json.get("schemaVersion").getAsInt());assertEquals("minecraft:overworld",json.getAsJsonObject("context").get("dimension").getAsString());
        assertEquals(3,json.get("width").getAsInt());assertTrue(json.get("planningOnly").getAsBoolean());assertFalse(json.get("demolitionAuthorized").getAsBoolean());assertFalse(json.getAsJsonArray("route").isEmpty());assertEquals(1,json.getAsJsonArray("waypoints").size());
        assertEquals(65,json.getAsJsonArray("route").get(0).getAsJsonObject().get("y").getAsDouble());assertEquals(1,archive.list().size());
        Path exported=archive.export(saved,temp.resolve("export"));assertEquals(Files.readString(saved),Files.readString(exported));
        assertThrows(java.io.IOException.class,()->new PlanArchive(temp.resolve("approved"),"other:minecraft:overworld").read(saved));
        assertThrows(java.io.IOException.class,()->archive.approveRoad(s,plan,-1,List.of(),""));assertThrows(java.io.IOException.class,()->PlanArchive.validateMaterial("Bad Material"));
        Files.writeString(saved,"{bad");assertTrue(archive.list().isEmpty());
    }
    @Test void reconstructionApprovalRetainsBeforeAfterAndRejectsBlockedProposals()throws Exception{
        var s=survey();int i=20*40+20;
        var proposal=new cz.dejvax.cityplanner.optimization.CityProposal(0,cz.dejvax.cityplanner.optimization.CityProposal.Problem.UNUSED_LAND,cz.dejvax.cityplanner.optimization.CityProposal.Solution.PARKING,i,i,i,"test",List.of("inspect"),List.of(i),(byte)0,0,0);
        var preview=cz.dejvax.cityplanner.optimization.CityOptimizer.preview(s,proposal,cz.dejvax.cityplanner.optimization.OptimizationRules.defaults(),PlanningSettings.defaults());
        var archive=new PlanArchive(temp,s.worldKey);var doc=archive.read(archive.approveProposal(s,preview));
        assertEquals("reconstruction",doc.get("kind").getAsString());assertTrue(doc.getAsJsonArray("route").isEmpty());assertEquals("LAND",doc.getAsJsonArray("changes").get(0).getAsJsonObject().get("beforeCategory").getAsString());assertEquals(Category.LAND,s.category(i));
        s.protectedLand.set(i);var blocked=cz.dejvax.cityplanner.optimization.CityOptimizer.preview(s,proposal,cz.dejvax.cityplanner.optimization.OptimizationRules.defaults(),PlanningSettings.defaults());assertThrows(java.io.IOException.class,()->archive.approveProposal(s,blocked));
    }
}
