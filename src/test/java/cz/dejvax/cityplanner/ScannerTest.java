package cz.dejvax.cityplanner;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ScannerTest {
    @Test void cancelledSavedSurveyCanContinueItsUnvisitedArea() throws Exception {
        var survey=new Survey(new ScanBounds(0,0,31,0,0,0),"world");
        WorldReader reader=new WorldReader() {
            public boolean isChunkLoaded(int x,int z) { return true; }
            public BlockSample block(int x,int y,int z) { return ScannerTest.block("grass_block"); }
        };
        var job=new ScanJob(survey,reader);job.tick(100_000_000,4);job.cancel();
        assertEquals(4,survey.sampledCells());assertFalse(survey.missing.isEmpty());
        var store=new SurveyStore(temp,"world");var loaded=store.load(store.save(survey.snapshot()),"world");
        finish(ScanJob.loaded(loaded));assertFalse(loaded.missing.isEmpty());
        finish(ScanJob.continueSurvey(loaded,reader,BlockPalette.defaults()));
        assertEquals(32,loaded.sampledCells());assertTrue(loaded.missing.isEmpty());
    }
    @Test void continuationPreservesSurveyAndReadsOnlyNewlyAvailableCells() throws Exception {
        var available = new java.util.HashSet<Integer>(); available.add(0);
        AtomicInteger reads = new AtomicInteger();
        var survey = new Survey(new ScanBounds(-16, 0, 15, 0, 0, 0), "same-world");
        WorldReader reader = new WorldReader() {
            public boolean isChunkLoaded(int x, int z) { return available.contains(x); }
            public BlockSample block(int x, int y, int z) { reads.incrementAndGet(); return ScannerTest.block("black_concrete"); }
        };
        var job = new ScanJob(survey, reader); finish(job);
        assertEquals(32, survey.visited); assertEquals(16, survey.sampledCells());
        survey.correctRegion(20, Category.PARKING); survey.protectedLand.set(20); survey.roadDirections[20] = 1;
        long identity = survey.createdAt;
        var store = new SurveyStore(temp, "same-world");
        var loaded = store.load(store.save(survey.snapshot()), "same-world");
        available.clear(); available.add(-1); // Old chunk unloads as the player explores.
        job = ScanJob.continueSurvey(loaded, reader, BlockPalette.defaults()); finish(job);
        assertSame(loaded, job.survey); assertEquals(identity, loaded.createdAt);
        assertEquals(32, reads.get()); assertEquals(32, loaded.sampledCells()); assertTrue(loaded.missing.isEmpty());
        assertEquals(Category.PARKING, loaded.category(20)); assertTrue(loaded.protectedLand.get(20)); assertEquals(1, loaded.roadDirections[20]);
    }
    @Test void unavailableContinuationDoesNotInventCoverageAndAirCountsAsSampled() {
        var survey = new Survey(new ScanBounds(0,0,31,0,0,0), "world");
        WorldReader reader = new WorldReader() {
            public boolean isChunkLoaded(int x,int z) { return x==0; }
            public BlockSample block(int x,int y,int z) { return BlockSample.AIR; }
        };
        finish(new ScanJob(survey,reader)); assertEquals(16,survey.sampledCells());
        finish(ScanJob.continueSurvey(survey,reader,BlockPalette.defaults()));
        assertEquals(16,survey.sampledCells()); assertEquals(1,survey.missing.size()); assertEquals(Category.UNKNOWN,survey.category(31));
    }
    @TempDir Path temp;
    static BlockSample block(String name) { return new BlockSample("minecraft:" + name, false, false, false, false, false); }
    static void finish(ScanJob job) {
        for (int i = 0; i < 10_000 && job.state() != ScanJob.State.COMPLETE; i++) job.tick(100_000_000, 10_000);
        assertEquals(ScanJob.State.COMPLETE, job.state());
    }
    @Test void reversedCornersAndNegativeChunks() {
        var b = ScanBounds.between(15, 5, -17, -2, -64, 319);
        assertEquals(33, b.width()); assertEquals(8, b.depth());
        assertEquals(-17, b.x(0)); assertEquals(15, b.x(b.size() - 1));
        assertThrows(IllegalArgumentException.class, () -> new ScanBounds(0, 0, 512, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new ScanBounds(0, 0, 0, 0, 4, 1));
    }
    @Test void boundedReadsPauseResumeCancelAndMissingChunks() {
        AtomicInteger reads = new AtomicInteger();
        var s = new Survey(new ScanBounds(-1, 0, 1, 0, 0, 100), "world");
        var job = new ScanJob(s, new WorldReader() {
            public boolean isChunkLoaded(int x, int z) { return x >= 0; }
            public BlockSample block(int x, int y, int z) { reads.incrementAndGet(); return y == 0 ? ScannerTest.block("grass_block") : BlockSample.AIR; }
        });
        job.tick(100_000_000, 7); assertTrue(reads.get() <= 7); assertEquals(1, s.visited);
        job.pauseOrResume(); int before = reads.get(); job.tick(100_000_000, 1000);
        assertEquals(before, reads.get()); assertEquals(ScanJob.State.PAUSED, job.state());
        job.pauseOrResume(); finish(job);
        assertEquals(202, reads.get()); assertEquals(Category.UNKNOWN, s.category(0));
        assertEquals(1, s.missing.size()); assertTrue(s.missing.contains(new Survey.MissingChunk(-1, 0)));
        assertEquals(Category.LAND, s.category(1)); assertEquals(0, s.heights[1]);
        var cancelled = new ScanJob(new Survey(s.bounds, "world"), null);
        cancelled.cancel(); cancelled.tick(1000, 1000); assertEquals(ScanJob.State.CANCELLED, cancelled.state());
    }
    @Test void unloadingMidColumnLeavesNoFabricatedSurface() {
        AtomicInteger reads = new AtomicInteger();
        var s = new Survey(new ScanBounds(0, 0, 0, 0, 0, 10), "world");
        var job = new ScanJob(s, new WorldReader() {
            public boolean isChunkLoaded(int x, int z) { return reads.get() < 3; }
            public BlockSample block(int x, int y, int z) { reads.incrementAndGet(); return ScannerTest.block("black_concrete"); }
        });
        finish(job); assertEquals(Category.UNKNOWN, s.category(0)); assertEquals(Short.MIN_VALUE, s.heights[0]);
        assertEquals(3, reads.get()); assertEquals(1, s.missing.size());
    }
    @Test void classificationsAreConservativeAndSignsOptional() {
        assertEquals(35, Classifier.classify(block("black_concrete"), false, false, false).confidence());
        assertEquals(Category.BUILDING, Classifier.classify(block("black_concrete"), false, true, false).category());
        assertEquals(Category.FARMLAND, Classifier.classify(block("farmland"), false, false, false).category());
        assertTrue(Classifier.sign("road_signs:stop_sign")); assertFalse(Classifier.sign("minecraft:oak_sign"));
        assertEquals(Category.WATER, Classifier.classify(new BlockSample("minecraft:water", false, false, false, true, false), false, false, false).category());
    }
    @Test void regionsDoNotWrapRowsAndCorrectionsPersist() throws Exception {
        var s = new Survey(new ScanBounds(0, 0, 2, 1, 0, 10), "world");
        s.categories[2] = s.categories[3] = (byte)Category.ROAD.ordinal(); s.visited = 6;
        s.surface[2] = "minecraft:black_concrete"; s.heights[2] = 4;
        finish(ScanJob.loaded(s));
        assertTrue(s.objects.isEmpty(),"Single cells remain editable without being counted as objects");
        assertTrue(s.regions[2]<0);assertTrue(s.regions[3]<0);
        s.correctRegion(2, Category.PARKING); assertEquals(Category.PARKING, s.category(2)); assertEquals(Category.ROAD, s.category(3));
        var store = new SurveyStore(temp, "world"); var saved = store.save(s.snapshot()); var loaded = store.load(saved, "world");
        assertEquals(Category.PARKING, loaded.category(2)); assertEquals(4, loaded.heights[2]);
        assertEquals(s.createdAt, loaded.createdAt); assertEquals(1, store.list().size());
        assertThrows(java.io.IOException.class, () -> store.load(saved, "other"));
        loaded.clearCorrections(); assertEquals(Category.ROAD, loaded.category(2));
    }
    @Test void snapshotIsIndependentAndCorruptFileRejected() throws Exception {
        var s = new Survey(new ScanBounds(0, 0, 0, 0, 0, 10), "world");
        var copy = s.snapshot(); s.categories[0] = 4; assertEquals(Category.UNKNOWN, copy.category(0));
        var store = new SurveyStore(temp, "world"); var path = store.save(copy);
        Files.write(path, new byte[]{1, 2, 3}); assertThrows(java.io.IOException.class, () -> store.load(path, "world"));
    }
    @Test void missingExportIncludesBlockCoordinates() throws Exception {
        var s = new Survey(new ScanBounds(-17, 0, 0, 0, 0, 1), "world"); s.missing.add(new Survey.MissingChunk(-2, 0));
        var store = new SurveyStore(temp, "world");
        assertTrue(Files.readString(store.exportMissing(s)).contains("-2,0,-32,0"));
    }
    @Test void sarosRegistryCompatibilityDoesNotMistakePavementOrPostsForSigns() {
        assertTrue(Classifier.sign("saros_road_signs_mod:schild_30"));
        assertTrue(Classifier.sign("saros_road_signs_mod:trafficlight_3"));
        assertTrue(Classifier.sign("saros_road_signs_mod:stopp_schild"));
        assertFalse(Classifier.sign("saros_road_signs_mod:asphalt"));
        assertFalse(Classifier.sign("saros_road_signs_mod:pfosten"));
        var asphalt = new BlockSample("saros_road_signs_mod:asphalt", false, false, false, false, false);
        assertEquals(new Classifier.Guess(Category.ROAD, 90), Classifier.classify(asphalt, false, false, false));
    }
    @Test void maximumPresetFormsOneRegionWithoutRecursiveOverflow() {
        var b = new ScanBounds(-256, -256, 255, 255, 0, 100);
        assertEquals(512 * 512, b.size()); var s = new Survey(b, "world");
        java.util.Arrays.fill(s.categories, (byte)Category.LAND.ordinal());
        finish(ScanJob.loaded(s)); assertEquals(1, s.objects.size()); assertEquals(b.size(), s.objects.getFirst().area());
    }
    @Test void twoMarkingBlocksDoNotProveAParkingLot() {
        var s = new Survey(new ScanBounds(0, 0, 6, 6, 0, 0), "world");
        var job = new ScanJob(s, new WorldReader() {
            public boolean isChunkLoaded(int x, int z) { return true; }
            public BlockSample block(int x, int y, int z) { return ScannerTest.block(x == 3 && (z == 2 || z == 4) ? "white_concrete" : "black_concrete"); }
        });
        finish(job); assertEquals(Category.ROAD, s.category(3 * 7 + 2));
    }
}
