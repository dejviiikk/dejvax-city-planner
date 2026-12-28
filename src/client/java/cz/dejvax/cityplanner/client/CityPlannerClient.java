package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
import cz.dejvax.cityplanner.storage.PlanArchive;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelResource;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class CityPlannerClient implements ClientModInitializer {
    public static CityPlannerClient INSTANCE;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> { var t = new Thread(r, "City Planner storage"); t.setDaemon(true); return t; });
    public ScanJob job;
    public String status = Texts.get("cityplanner.legacy.000");
    public boolean busy;
    public boolean autoContinue = true;
    private int coverageTicks;
    public void scanAroundPlayer() {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        if (job != null && job.active()) return;
        int x = Math.clamp(client.player.blockPosition().getX() - 256, -30_000_000, 30_000_000 - 511);
        int z = Math.clamp(client.player.blockPosition().getZ() - 256, -30_000_000, 30_000_000 - 511);
        start(new ScanBounds(x, z, x + 511, z + 511, client.level.getMinY(), client.level.getMaxY()));
        autoContinue = true;
    }
    public void continueScan() {
        var client = Minecraft.getInstance();
        if (busy || job == null || job.active() || client.level == null) return;
        job = ScanJob.continueSurvey(job.survey, new MinecraftWorldReader(client.level), palette);
        autoContinue = true;
    }
    private ClientLevel currentLevel;
    private String worldKey;
    private KeyMapping open;
    public int[] point1, point2;
    public BlockPalette palette=BlockPalette.defaults();
    private Path palettePath(){return FabricLoader.getInstance().getConfigDir().resolve("dejvax-city-planner-palettes.json");}
    public final PlanningController planning = new PlanningController();
    public final OptimizationController optimization=new OptimizationController();
    @Override public void onInitializeClient() {
        INSTANCE = this;
        Texts.setResolver(key -> net.minecraft.network.chat.Component.translatable(key).getString());
        try{palette=BlockPalette.load(palettePath());}catch(java.io.IOException e){status=Texts.get("cityplanner.legacy.001")+e.getMessage();}
        ClientUpdateChecker.initialize();
        register();
    }
    private void register() {
        RoadPreview.register();
        OptimizationPreview.register();
        UseItemCallback.EVENT.register((player,level,hand)->openTablet(player,level,hand));
        UseBlockCallback.EVENT.register((player,level,hand,hit)->openTablet(player,level,hand));
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dejvax_city_planner.open", InputConstants.KEY_M,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("dejvax_city_planner", "planner"))));
        var first = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dejvax_city_planner.first", InputConstants.KEY_LBRACKET, open.getCategory()));
        var second = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dejvax_city_planner.second", InputConstants.KEY_RBRACKET, open.getCategory()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != currentLevel) {
                if (job != null) job.cancel();
                currentLevel = client.level; job = null; worldKey = currentLevel == null ? null : identify(client);
                point1 = point2 = null;
                status = Texts.get("cityplanner.legacy.000");
            }
            if (client.level != null && job != null) job.tick(2_000_000, 8192);
            if (++coverageTicks % 40 == 0 && !busy && autoContinue && client.level != null && job != null && job.state() == ScanJob.State.COMPLETE) {
                for (var chunk : job.survey.missing) {
                    if (client.level.getChunkSource().getChunk(chunk.x(), chunk.z(), net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) != null) { continueScan(); break; }
                }
            }
            planning.tick(job);
            optimization.tick(job,planning.settings);
            OptimizationPreview.publish(optimization.preview,optimization.after,optimization.visible);
            while (open.consumeClick()) if (client.level != null && client.gui.screen() == null) client.gui.setScreen(new TabletScreen());
            while (first.consumeClick()) select(client, true);
            while (second.consumeClick()) select(client, false);
        });
    }
    private InteractionResult openTablet(net.minecraft.world.entity.player.Player player,net.minecraft.world.level.Level level,net.minecraft.world.InteractionHand hand){
        if(!level.isClientSide()||!FabricLoader.getInstance().isModLoaded("dejvax_city_planner_tablet")
            ||!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.minecraft.resources.Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","availability")))return InteractionResult.PASS;
        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem());
        if(!id.toString().equals("dejvax_city_planner_tablet:planning_tablet"))return InteractionResult.PASS;
        Minecraft.getInstance().execute(()->Minecraft.getInstance().gui.setScreen(new TabletScreen()));return InteractionResult.SUCCESS;
    }
    private void select(Minecraft client, boolean first) {
        if (client.player == null || client.gui.screen() != null) return;
        var pos = client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                ? hit.getBlockPos() : client.player.blockPosition();
        if (first) point1 = new int[]{pos.getX(), pos.getZ()}; else point2 = new int[]{pos.getX(), pos.getZ()};
        client.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(Texts.get("cityplanner.legacy.016") + (first ? 1 : 2) + ": " + pos.getX() + ", " + pos.getZ()));
    }
    private String identify(Minecraft client) {
        String identity;
        if (client.getSingleplayerServer() != null)
            identity = "local:" + client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        else identity = "server:" + (client.getCurrentServer() == null ? "unknown" : client.getCurrentServer().ip);
        return SurveyStore.key(identity) + ":" + client.level.dimension().identifier();
    }
    public void start(ScanBounds bounds) {
        var client = Minecraft.getInstance();
        if (client.level == null || busy) return;
        if (job != null && job.active()) throw new IllegalStateException(Texts.get("cityplanner.legacy.013"));
        if (bounds.minY() < client.level.getMinY() || bounds.maxY() > client.level.getMaxY())
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.014") + client.level.getMinY() + Texts.get("cityplanner.legacy.015") + client.level.getMaxY());
        job = new ScanJob(new Survey(bounds, worldKey), new MinecraftWorldReader(client.level),palette);
        status = Texts.get("cityplanner.legacy.002");
    }
    public Survey survey() { return job == null ? null : job.survey; }
    private SurveyStore store() { return new SurveyStore(FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/surveys"), worldKey); }
    private PlanArchive archive(){return new PlanArchive(FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/approved"),worldKey);}
    private Path exports(){return FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/exports");}
    public void reloadPalette(){if(busy)return;async(()->BlockPalette.load(palettePath()),value->{palette=value;status=Texts.get("cityplanner.legacy.003");});}
    public void editPalette(String id,int category){
        if(busy)return;try{
            var roads=new TreeSet<>(palette.roads());var walks=new TreeSet<>(palette.sidewalks());var signs=new TreeSet<>(palette.signs());
            Set<String> selected=category==0?roads:category==1?walks:signs;boolean remove=selected.contains(id);
            roads.remove(id);walks.remove(id);signs.remove(id);if(!remove)selected.add(id);
            var changed=new BlockPalette(roads,walks,signs);async(()->{changed.save(palettePath());return changed;},value->{palette=value;status=Texts.get("cityplanner.legacy.004");});
        }catch(IllegalArgumentException e){status=Texts.get("cityplanner.legacy.005")+id;}
    }
    public void approveRoad(int variant){
        if(busy||survey()==null||planning.plan==null||!planning.current(survey()))return;
        var snapshot=survey().snapshot();var plan=planning.plan;var via=List.copyOf(planning.waypoints);String material=planning.materialProfile;var archive=archive();Path exports=exports();
        async(()->{Path path=archive.approveRoad(snapshot,plan,variant,via,material);return archive.export(path,exports);},path->status=Texts.get("cityplanner.legacy.006")+path.getFileName());
    }
    public void approveProposal(){
        if(busy||survey()==null||optimization.preview==null||!optimization.current(survey()))return;var snapshot=survey().snapshot();var preview=optimization.preview;var archive=archive();Path exports=exports();
        async(()->{Path path=archive.approveProposal(snapshot,preview);return archive.export(path,exports);},path->status=Texts.get("cityplanner.legacy.006")+path.getFileName());
    }
    public void listApprovals(Consumer<List<PlanArchive.Summary>> callback){if(busy||worldKey==null)return;var archive=archive();async(archive::list,callback);}
    public void exportApproved(Path path){if(busy||worldKey==null)return;var archive=archive();Path exports=exports();async(()->archive.export(path,exports),p->status="JSON: "+p.getFileName());}
    public void save() {
        if (busy || job == null || job.active()) return;
        var snapshot = survey().snapshot(); var store = store();
        async(() -> store.save(snapshot), path -> status = Texts.get("cityplanner.legacy.007") + path.getFileName());
    }
    public void exportMissing() {
        if (busy || survey() == null) return;
        var snapshot = survey().snapshot(); var store = store();
        async(() -> store.exportMissing(snapshot), path -> status = Texts.get("cityplanner.legacy.008") + path.getFileName());
    }
    public void exportProposal(){
        if(busy||survey()==null||optimization.preview==null)return;
        var snapshot=survey().snapshot();var preview=optimization.preview;var store=store();
        async(()->store.exportProposal(snapshot,preview),path->status=Texts.get("cityplanner.legacy.009")+path.getFileName());
    }
    public void list(Consumer<List<Path>> callback) {
        if (busy || worldKey == null) return;
        var store = store(); async(store::list, callback);
    }
    public void load(Path path) {
        if (busy || (job != null && job.active())) return;
        var store = store(); String expected = worldKey;
        async(() -> store.load(path, expected), s -> { job = ScanJob.loaded(s); status = Texts.get("cityplanner.legacy.010"); });
    }
    private <T> void async(Callable<T> work, Consumer<T> done) {
        busy = true; status = Texts.get("cityplanner.legacy.011"); String expected = worldKey; ClientLevel level = currentLevel;
        CompletableFuture.supplyAsync(() -> {
            try { return work.call(); } catch (Exception e) { throw new CompletionException(e); }
        }, IO).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
            busy = false;
            if (currentLevel != level || !Objects.equals(expected, worldKey)) return;
            if (error != null) status = Texts.get("cityplanner.legacy.012") + error.getCause().getMessage(); else done.accept(result);
        }));
    }
}
