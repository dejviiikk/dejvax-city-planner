package cz.dejvax.cityplanner.scan;

/** Cooperative state machine. Even an individual tall column can yield between blocks. */
public final class ScanJob {
    public enum State { SCANNING, ANALYZING, PAUSED, COMPLETE, CANCELLED }
    public final Survey survey;
    private final WorldReader world;
    private final BlockPalette palette;
    private State state = State.SCANNING, resume = State.SCANNING;
    private int index, y, topY, builtCount;
    private BlockSample top = BlockSample.AIR;
    private boolean sign, farm, started;
    private RegionAnalyzer analyzer;
    private ContextAnalyzer context;
    public ScanJob(Survey survey, WorldReader world) { this(survey,world,BlockPalette.defaults()); }
    public ScanJob(Survey survey,WorldReader world,BlockPalette palette){this.survey=survey;this.world=world;this.palette=palette;}
    public static ScanJob loaded(Survey survey) {
        survey.refreshMissing();
        ScanJob job = new ScanJob(survey, null); job.state = State.ANALYZING; job.analyzer = new RegionAnalyzer(survey); return job;
    }
    /** Continue the same survey, retaining sampled cells, corrections and identity. */
    public static ScanJob continueSurvey(Survey survey, WorldReader world, BlockPalette palette) {
        survey.missing.clear();
        survey.visited = 0;
        return new ScanJob(survey, world, palette);
    }
    public State state() { return state; }
    public boolean active() { return state == State.SCANNING || state == State.ANALYZING || state == State.PAUSED; }
    public void pauseOrResume() {
        if (state == State.PAUSED) state = resume;
        else if (active()) { resume = state; state = State.PAUSED; }
    }
    public void cancel() { if (active()) { state = State.CANCELLED; survey.refreshMissing(); } }
    public void tick(long budgetNanos, int maxReads) {
        if (state == State.PAUSED || !active()) return;
        long start = System.nanoTime(); int reads = 0;
        while (reads++ < maxReads && System.nanoTime() - start < budgetNanos) {
            if (state == State.ANALYZING) {
                if (context != null) {
                    if (context.step()) { context = null; analyzer = new RegionAnalyzer(survey); }
                    continue;
                }
                if (analyzer.step()) { state = State.COMPLETE; survey.revision++; return; }
                continue;
            }
            if (index >= survey.bounds.size()) {
                context = new ContextAnalyzer(survey); state = State.ANALYZING; continue;
            }
            int x = survey.bounds.x(index), z = survey.bounds.z(index);
            if (!survey.surface[index].isEmpty()) { finishMissing(); continue; }
            // Recheck every block: a chunk may unload while a tall column yields.
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                survey.missing.add(new Survey.MissingChunk(x >> 4, z >> 4)); finishMissing(); continue;
            }
            if (!started) { y = survey.bounds.maxY(); topY = Short.MIN_VALUE; top = BlockSample.AIR; builtCount = 0; sign = farm = false; started = true; }
            BlockSample block = world.block(x, y, z);
            if (!block.air()) {
                if (topY == Short.MIN_VALUE) { topY = y; top = block; }
                sign |= palette.signs().contains(block.id())||Classifier.sign(block.id()); farm |= block.crop() || block.id().equals("minecraft:farmland");
                // Deep foundations, buried ruins and unrelated lower floors do not describe the surface object.
                if (y>=topY-8 && Classifier.construction(block.id())) builtCount++;
            }
            if (--y < survey.bounds.minY()) {
                var guess = Classifier.classify(top, sign, builtCount >= 3, farm,palette);
                survey.heights[index] = (short) topY; survey.surface[index] = top.id();
                survey.categories[index] = (byte) guess.category().ordinal(); survey.confidence[index] = (byte) guess.confidence();
                finishMissing();
            }
        }
    }
    private void finishMissing() { index++; started = false; survey.visited = index; survey.revision++; }
}
