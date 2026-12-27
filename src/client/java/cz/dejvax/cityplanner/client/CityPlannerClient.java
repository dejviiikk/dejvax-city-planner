package cz.dejvax.cityplanner.client;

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
    public String status = "Připrav nový průzkum města.";
    public boolean busy;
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
        try{palette=BlockPalette.load(palettePath());}catch(java.io.IOException e){status="Palette error: "+e.getMessage();}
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
                status = "Připrav nový průzkum města.";
            }
            if (client.level != null && job != null) job.tick(2_000_000, 8192);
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
        client.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("City Planner · bod " + (first ? 1 : 2) + ": " + pos.getX() + ", " + pos.getZ()));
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
        if (job != null && job.active()) throw new IllegalStateException("Nejprve ukonči probíhající průzkum.");
        if (bounds.minY() < client.level.getMinY() || bounds.maxY() > client.level.getMaxY())
            throw new IllegalArgumentException("Výška musí být uvnitř dimenze: " + client.level.getMinY() + " až " + client.level.getMaxY());
        job = new ScanJob(new Survey(bounds, worldKey), new MinecraftWorldReader(client.level),palette);
        status = "Skenování pouze načtených chunků; svět zůstává beze změn.";
    }
    public Survey survey() { return job == null ? null : job.survey; }
    private SurveyStore store() { return new SurveyStore(FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/surveys"), worldKey); }
    private PlanArchive archive(){return new PlanArchive(FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/approved"),worldKey);}
    private Path exports(){return FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/exports");}
    public void reloadPalette(){if(busy)return;async(()->BlockPalette.load(palettePath()),value->{palette=value;status="Palette loaded. Applies to the next scan.";});}
    public void editPalette(String id,int category){
        if(busy)return;try{
            var roads=new TreeSet<>(palette.roads());var walks=new TreeSet<>(palette.sidewalks());var signs=new TreeSet<>(palette.signs());
            Set<String> selected=category==0?roads:category==1?walks:signs;boolean remove=selected.contains(id);
            roads.remove(id);walks.remove(id);signs.remove(id);if(!remove)selected.add(id);
            var changed=new BlockPalette(roads,walks,signs);async(()->{changed.save(palettePath());return changed;},value->{palette=value;status="Palette saved. Applies to the next scan.";});
        }catch(IllegalArgumentException e){status="Invalid registry ID: "+id;}
    }
    public void approveRoad(int variant){
        if(busy||survey()==null||planning.plan==null||!planning.current(survey()))return;
        var snapshot=survey().snapshot();var plan=planning.plan;var via=List.copyOf(planning.waypoints);String material=planning.materialProfile;var archive=archive();Path exports=exports();
        async(()->{Path path=archive.approveRoad(snapshot,plan,variant,via,material);return archive.export(path,exports);},path->status="Approved planning record / JSON: "+path.getFileName());
    }
    public void approveProposal(){
        if(busy||survey()==null||optimization.preview==null||!optimization.current(survey()))return;var snapshot=survey().snapshot();var preview=optimization.preview;var archive=archive();Path exports=exports();
        async(()->{Path path=archive.approveProposal(snapshot,preview);return archive.export(path,exports);},path->status="Approved planning record / JSON: "+path.getFileName());
    }
    public void listApprovals(Consumer<List<PlanArchive.Summary>> callback){if(busy||worldKey==null)return;var archive=archive();async(archive::list,callback);}
    public void exportApproved(Path path){if(busy||worldKey==null)return;var archive=archive();Path exports=exports();async(()->archive.export(path,exports),p->status="JSON: "+p.getFileName());}
    public void save() {
        if (busy || job == null || job.active()) return;
        var snapshot = survey().snapshot(); var store = store();
        async(() -> store.save(snapshot), path -> status = "Uloženo: " + path.getFileName());
    }
    public void exportMissing() {
        if (busy || survey() == null) return;
        var snapshot = survey().snapshot(); var store = store();
        async(() -> store.exportMissing(snapshot), path -> status = "Seznam chunků: " + path.getFileName());
    }
    public void exportProposal(){
        if(busy||survey()==null||optimization.preview==null)return;
        var snapshot=survey().snapshot();var preview=optimization.preview;var store=store();
        async(()->store.exportProposal(snapshot,preview),path->status="Export návrhu: "+path.getFileName());
    }
    public void list(Consumer<List<Path>> callback) {
        if (busy || worldKey == null) return;
        var store = store(); async(store::list, callback);
    }
    public void load(Path path) {
        if (busy || (job != null && job.active())) return;
        var store = store(); String expected = worldKey;
        async(() -> store.load(path, expected), s -> { job = ScanJob.loaded(s); status = "Načten uložený průzkum."; });
    }
    private <T> void async(Callable<T> work, Consumer<T> done) {
        busy = true; status = "Pracuji se soubory…"; String expected = worldKey; ClientLevel level = currentLevel;
        CompletableFuture.supplyAsync(() -> {
            try { return work.call(); } catch (Exception e) { throw new CompletionException(e); }
        }, IO).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
            busy = false;
            if (currentLevel != level || !Objects.equals(expected, worldKey)) return;
            if (error != null) status = "Chyba souboru: " + error.getCause().getMessage(); else done.accept(result);
        }));
    }
}
