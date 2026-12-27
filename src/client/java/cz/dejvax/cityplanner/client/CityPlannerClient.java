package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.storage.SurveyStore;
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
    public final PlanningController planning = new PlanningController();
    public final OptimizationController optimization=new OptimizationController();
    @Override public void onInitializeClient() {
        INSTANCE = this;
        register();
    }
    private void register() {
        RoadPreview.register();
        OptimizationPreview.register();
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
            while (open.consumeClick()) if (client.level != null && client.gui.screen() == null) client.gui.setScreen(new PlannerScreen());
            while (first.consumeClick()) select(client, true);
            while (second.consumeClick()) select(client, false);
        });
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
        job = new ScanJob(new Survey(bounds, worldKey), new MinecraftWorldReader(client.level));
        status = "Skenování pouze načtených chunků; svět zůstává beze změn.";
    }
    public Survey survey() { return job == null ? null : job.survey; }
    private SurveyStore store() { return new SurveyStore(FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/surveys"), worldKey); }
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
