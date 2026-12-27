package cz.dejvax.cityplanner.client;

import com.mojang.blaze3d.platform.InputConstants;
import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.util.EnumSet;

/** Creates its own disposable world. Fixture writes are test setup, never production scanner code. */
public final class PlannerClientTest implements FabricClientGameTest {
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    @Override public void runTest(ClientGameTestContext context) {
        try (var singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksDownload();
            verifyTabletMode(context,singleplayer);
            context.getInput().resizeWindow(1280, 720);
            context.runOnClient(client -> { client.options.guiScale().set(2); client.resizeGui(); });
            int[] corner = context.computeOnClient(client -> new int[]{client.player.blockPosition().getX() >> 4 << 4, client.player.blockPosition().getZ() >> 4 << 4});
            int x0 = corner[0], z0 = corner[1];
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    for (int y = 98; y <= 110; y++) level.setBlock(new BlockPos(x0 + x, y, z0 + z), Blocks.AIR.defaultBlockState(), 3);
                    var block = z < 4 ? Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK) : x < 4 ? Blocks.WATER : x >= 12 ? Blocks.OAK_LEAVES : z >= 12 ? Blocks.FARMLAND : Blocks.GRASS_BLOCK;
                    level.setBlock(new BlockPos(x0 + x, 100, z0 + z), block.defaultBlockState(), 3);
                    if (x >= 6 && x <= 9 && z >= 6 && z <= 9) for (int y = 101; y <= 104; y++)
                        level.setBlock(new BlockPos(x0 + x, y, z0 + z), Blocks.BRICKS.defaultBlockState(), 3);
                }
            });
            singleplayer.getConnection().waitForClientboundPackets();
            context.waitFor(client -> client.level.getBlockState(new BlockPos(x0 + 7, 104, z0 + 7)).is(Blocks.BRICKS));
            context.getInput().pressKey(InputConstants.KEY_M);
            context.waitForScreen(TabletScreen.class);context.takeScreenshot("20-tablet-home");
            context.clickScreenButton("cityplanner.tablet.palette");context.waitForScreen(PaletteScreen.class);
            context.takeScreenshot("21-block-palettes");context.clickScreenButton("gui.back");
            context.clickScreenButton("cityplanner.tablet.map");
            context.waitForScreen(PlannerScreen.class);
            context.clickScreenButton("Nový sken"); context.waitForScreen(ScanSetupScreen.class);
            context.takeScreenshot("01-scan-setup"); context.clickScreenButton("Zpět");
            context.runOnClient(client -> {
                var app = CityPlannerClient.INSTANCE;
                app.start(new ScanBounds(x0, z0, x0 + 15, z0 + 15, 98, 110)); app.job.pauseOrResume();
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var app = CityPlannerClient.INSTANCE; require(app.job.state() == ScanJob.State.PAUSED, "Pause must persist");
                require(app.survey().visited == 0, "Paused job read blocks"); app.job.pauseOrResume();
            });
            context.waitFor(client -> CityPlannerClient.INSTANCE.job.state() == ScanJob.State.COMPLETE);
            context.waitTicks(6);
            context.runOnClient(client -> {
                var s = CityPlannerClient.INSTANCE.survey(); var types = EnumSet.noneOf(Category.class);
                for (int i = 0; i < s.bounds.size(); i++) types.add(s.category(i));
                require(types.containsAll(EnumSet.of(Category.ROAD, Category.WATER, Category.FOREST, Category.FARMLAND, Category.BUILDING, Category.LAND)), "Fixture classification missing categories: " + types);
                require(s.missing.isEmpty(), "Loaded fixture marked missing");
                var screen = (PlannerScreen)client.gui.screen();
                double x = (screen.width - 150) / 2.0, y = (screen.height + 13) / 2.0;
                var click = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
                require(screen.mouseClicked(click, false), "Map click was not handled"); screen.mouseReleased(click);
                screen.mouseScrolled(x, y, 0, 2);
            });
            context.takeScreenshot("02-survey-map");
            context.clickScreenButton("Detail / oprava"); context.waitForScreen(ObjectDetailScreen.class);
            context.takeScreenshot("03-object-detail"); context.clickScreenButton("Chránit pozemek");
            context.clickScreenButton("Detail / oprava"); context.clickScreenButton("Použít");
            context.clickScreenButton("Vrstvy"); context.waitForScreen(LayersScreen.class);
            context.takeScreenshot("04-layers"); context.clickScreenButton("Zpět na mapu");
            context.clickScreenButton("Uložit"); context.waitFor(client -> !CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton("Uložené"); context.waitForScreen(SurveyLibraryScreen.class);
            context.waitFor(client -> !CityPlannerClient.INSTANCE.busy); context.takeScreenshot("05-library");
            String savedButton = context.computeOnClient(client -> client.gui.screen().children().stream()
                    .filter(child -> child instanceof net.minecraft.client.gui.components.Button)
                    .map(child -> ((net.minecraft.client.gui.components.Button)child).getMessage().getString())
                    .filter(label -> label.matches("[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}.*")).findFirst().orElseThrow());
            context.clickScreenButton(savedButton);
            context.waitFor(client -> !CityPlannerClient.INSTANCE.busy && CityPlannerClient.INSTANCE.job.state() == ScanJob.State.COMPLETE);
            context.runOnClient(client -> {
                var s = CityPlannerClient.INSTANCE.survey();
                require(s.heights[8 * 16 + 8] == 104, "Saved map height was not restored");
                require(s.overrides[8 * 16 + 8] >= 0, "Manual correction was not restored");
                require(s.protectedLand.get(8 * 16 + 8), "Protected parcel was not restored");
            });
            context.waitFor(client -> !CityPlannerClient.INSTANCE.planning.busy() && CityPlannerClient.INSTANCE.planning.network != null);
            context.clickScreenButton("Plánování silnic"); context.waitForScreen(RoadPlanningScreen.class);
            context.takeScreenshot("07-road-network");
            context.clickScreenButton("Analýza / místa"); context.waitForScreen(NetworkDetailsScreen.class);
            context.takeScreenshot("08-network-places"); context.clickScreenButton("Zpět");
            context.clickScreenButton("Nastavení"); context.waitForScreen(PlanningSettingsScreen.class);
            context.runOnClient(client -> {
                var boxes = client.gui.screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox)
                        .map(c -> (net.minecraft.client.gui.components.EditBox)c).toList();
                boxes.get(1).setValue("1");
            });
            context.takeScreenshot("09-road-settings"); context.clickScreenButton("Použít nastavení");
            context.clickScreenButton("Bod A"); context.waitForScreen(PlannerScreen.class); context.waitTicks(2);
            selectMapPoint(context, 5, 5);
            context.waitForScreen(RoadPlanningScreen.class); context.clickScreenButton("Bod B"); context.waitTicks(2);
            selectMapPoint(context, 10, 11);
            context.waitForScreen(RoadPlanningScreen.class); context.clickScreenButton("3 varianty");
            context.waitFor(client -> !CityPlannerClient.INSTANCE.planning.busy() && CityPlannerClient.INSTANCE.planning.plan != null);
            context.runOnClient(client -> {
                var planner = CityPlannerClient.INSTANCE.planning;
                require(planner.plan.variants().size() == 3, "Three road objectives missing");
                for (var v : planner.plan.variants()) {
                    require(v.found(), "Fixture road search failed: "+v.failure());
                    require(v.metrics().buildingCells() == 0, "Road crossed an avoided building");
                    require(v.metrics().maxSlopePercent() <= planner.settings.maxSlopePercent()+1e-6, "Slope limit violated");
                }
            });
            context.waitTicks(2); context.takeScreenshot("10-road-variants");
            context.clickScreenButton("+ Via (0)");context.waitForScreen(PlannerScreen.class);context.waitTicks(2);selectMapPoint(context,5,10);
            context.waitForScreen(RoadPlanningScreen.class);context.clickScreenButton("3 varianty");
            context.waitFor(client->!CityPlannerClient.INSTANCE.planning.busy()&&CityPlannerClient.INSTANCE.planning.plan!=null);
            context.runOnClient(client->{
                var app=CityPlannerClient.INSTANCE;require(app.planning.waypoints.size()==1,"Waypoint UI did not retain point");
                for(var variant:app.planning.plan.variants()){require(variant.found(),variant.failure());require(variant.points().stream().anyMatch(p->p.x()==x0+5&&p.z()==z0+10),"Variant missed waypoint");}
            });
            context.waitTicks(2);
            context.runOnClient(client->{var approve=client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button b&&b.active&&b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("cityplanner.approve").getString())).map(c->(net.minecraft.client.gui.components.Button)c).findFirst().orElseThrow();approve.onPress(new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));});
            context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            context.runOnClient(client->{
                var root=net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("dejvax-city-planner/exports");
                try(var files=java.nio.file.Files.list(root)){
                    var file=files.filter(p->p.toString().endsWith(".json")).findFirst().orElseThrow();
                    var json=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file)).getAsJsonObject();
                    require(json.get("schemaVersion").getAsInt()==1,"Wrong JSON schema");require(!json.getAsJsonArray("route").isEmpty(),"JSON has no route");
                    require(json.getAsJsonArray("waypoints").size()==1,"JSON lost waypoint");require(!json.get("demolitionAuthorized").getAsBoolean(),"Approval authorized demolition");
                }catch(java.io.IOException e){throw new AssertionError(e);}
            });
            context.clickScreenButton("Nejkratší"); context.waitForScreen(PlannerScreen.class); context.waitTicks(6);
            context.takeScreenshot("11-road-map-preview");
            context.setScreen(() -> null);
            singleplayer.getServer().runCommand("gamemode spectator @a");
            singleplayer.getServer().runCommand("tp @a "+(x0+8)+" 119 "+(z0+22)+" 180 55");
            singleplayer.getConnection().waitForClientboundPackets(); context.waitTicks(10);
            context.waitFor(client -> RoadPreview.lastRenderedSegments > 0);
            context.takeScreenshot("12-road-world-preview");
            context.runOnClient(client -> CityPlannerClient.INSTANCE.planning.worldPreview = false);
            context.waitTicks(3); context.runOnClient(client -> require(RoadPreview.lastRenderedSegments == 0,"World preview toggle did not hide graphics"));
            context.runOnClient(client -> {
                var planner = CityPlannerClient.INSTANCE.planning; planner.calculate();
                require(planner.busy(),"Replanning did not start"); planner.cancel(); require(!planner.busy(),"Cancellation did not clear pending task");
            });
            context.setScreen(PlannerScreen::new);
            context.clickScreenButton("cityplanner.tablet.menu");context.waitForScreen(TabletScreen.class);context.clickScreenButton("cityplanner.tablet.approved");
            context.waitForScreen(ApprovedPlansScreen.class);context.waitFor(client->!CityPlannerClient.INSTANCE.busy);context.waitTicks(2);context.takeScreenshot("22-approved-history");
            context.clickScreenButton("gui.back");context.clickScreenButton("cityplanner.tablet.map");
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null);
            context.clickScreenButton("Optimalizace města");context.waitForScreen(OptimizationScreen.class);
            context.takeScreenshot("13-city-optimization");
            context.clickScreenButton("Pravidla");context.waitForScreen(OptimizationRulesScreen.class);
            context.takeScreenshot("14-optimization-rules");context.clickScreenButton("Použít pravidla");
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy());
            context.clickScreenButton("Jednosměrky");context.waitForScreen(TrafficAnnotationScreen.class);
            context.runOnClient(client->{
                var boxes=client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).toList();
                boxes.get(0).setValue(""+x0);boxes.get(1).setValue(""+z0);boxes.get(2).setValue(""+(x0+15));boxes.get(3).setValue(""+(z0+3));
            });
            context.clickScreenButton("Směr: Neurčeno / obousměrně");
            context.takeScreenshot("15-one-way-annotation");context.clickScreenButton("Uložit označení do mapy");
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null);
            context.waitFor(client->client.gui.screen().children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.active&&b.getMessage().getString().startsWith("Budova bez přístupu")));
            String proposalButton=context.computeOnClient(client->client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button)
                    .map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).filter(label->label.startsWith("Budova bez přístupu")).findFirst().orElseThrow());
            context.clickScreenButton(proposalButton);context.waitForScreen(ProposalDetailScreen.class);
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy());
            context.runOnClient(client->{var preview=CityPlannerClient.INSTANCE.optimization.preview;require(preview!=null,"Missing proposal preview: "+CityPlannerClient.INSTANCE.optimization.status);require(preview.feasible(),preview.limitation());require(preview.impact().buildings()==0,"Access proposal touches building");});
            context.waitTicks(2);context.takeScreenshot("16-proposal-detail");
            context.clickScreenButton("Export návrhu");context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton("Po");context.clickScreenButton("Mapa / náhled");context.waitForScreen(PlannerScreen.class);context.waitTicks(6);
            context.takeScreenshot("17-city-after-map");context.setScreen(()->null);
            context.waitFor(client->OptimizationPreview.lastRenderedCells>0);context.takeScreenshot("18-city-after-world");
            context.runOnClient(client->CityPlannerClient.INSTANCE.optimization.after=false);context.waitTicks(3);
            context.takeScreenshot("19-city-before-world");
            context.runOnClient(client->{CityPlannerClient.INSTANCE.optimization.visible=false;require(CityPlannerClient.INSTANCE.survey().roadDirections[0]==1,"Traffic annotation changed during preview");});
            context.waitTicks(3);context.runOnClient(client->require(OptimizationPreview.lastRenderedCells==0,"Optimization preview did not hide"));
            context.setScreen(PlannerScreen::new);context.clickScreenButton("Uložit");context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton("Uložené");context.waitForScreen(SurveyLibraryScreen.class);context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            String annotatedSaved=context.computeOnClient(client->client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button)
                    .map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).filter(label->label.matches("[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}.*")).findFirst().orElseThrow());
            context.clickScreenButton(annotatedSaved);context.waitFor(client->!CityPlannerClient.INSTANCE.busy&&CityPlannerClient.INSTANCE.job.state()==ScanJob.State.COMPLETE);
            context.runOnClient(client->require(CityPlannerClient.INSTANCE.survey().roadDirections[0]==1,"Traffic annotation did not survive saved survey reload"));
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                require(level.getBlockState(new BlockPos(x0 + 7, 104, z0 + 7)).is(Blocks.BRICKS), "Scanner changed building");
                require(level.getBlockState(new BlockPos(x0 + 7, 100, z0 + 2)).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK)), "Scanner changed road");
            });
            context.runOnClient(client -> CityPlannerClient.INSTANCE.start(new ScanBounds(x0 + 2048, z0, x0 + 2063, z0 + 15, 100, 100)));
            context.waitFor(client -> CityPlannerClient.INSTANCE.job.state() == ScanJob.State.COMPLETE);
            context.runOnClient(client -> {
                require(CityPlannerClient.INSTANCE.survey().missing.size() == 1, "Unloaded chunk was not reported");
                require(CityPlannerClient.INSTANCE.planning.plan == null, "Old road preview survived a replacement survey");
                require(CityPlannerClient.INSTANCE.optimization.preview==null,"Optimization preview survived a replacement survey");
            });
            context.clickScreenButton("Chunky"); context.waitForScreen(MissingChunksScreen.class);
            context.clickScreenButton("Export CSV"); context.waitFor(client -> !CityPlannerClient.INSTANCE.busy);
            context.takeScreenshot("06-missing-chunks");
            context.setScreen(() -> null);
        }
        verifyUpdates(context);
    }
    private void verifyTabletMode(ClientGameTestContext context,net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world){
        boolean addon=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dejvax_city_planner_tablet");
        var id=net.minecraft.resources.Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","planning_tablet");
        context.runOnClient(client->{boolean registered=net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id);require(registered==addon,"Client-only mode registered an item or add-on is missing");});
        if(!addon)return;
        world.getServer().runOnServer(server->{var player=world.getConnection().getServerPlayer();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id).getDefaultInstance());});
        world.getConnection().waitForClientboundPackets();
        context.waitFor(client->client.player.getMainHandItem().getItem()==net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id)
                &&net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.minecraft.resources.Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","availability")));
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);context.waitForScreen(TabletScreen.class);context.takeScreenshot("23-real-tablet-use");context.setScreen(()->null);
        context.runOnClient(client->{
            var screen=new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(client.player,client.level.enabledFeatures(),false);client.gui.setScreen(screen);
            var tab=net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","planner"));
            require(screen.setSelectedTab(tab),"Tablet category missing");require(tab.getDisplayItems().size()==1,"Tablet category should contain exactly one tool");
            for(var vanilla:net.minecraft.world.item.CreativeModeTabs.allTabs())if(net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(vanilla).getNamespace().equals("minecraft")&&vanilla.getType()==net.minecraft.world.item.CreativeModeTab.Type.CATEGORY)
                require(vanilla.getDisplayItems().stream().noneMatch(stack->stack.getItem()==net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id)),"Tablet leaked to a vanilla category");
        });context.waitTicks(3);context.takeScreenshot("24-tablet-creative-category");context.setScreen(()->null);
    }
    private void verifyUpdates(ClientGameTestContext context){
        try{
            var config=java.nio.file.Files.createTempDirectory("city-planner-updates-").resolve("preferences.json");var ref=new java.util.concurrent.atomic.AtomicReference<ClientUpdateChecker>();var count=new java.util.concurrent.atomic.AtomicInteger();
            String fixture="{\"schemaVersion\":1,\"mods\":[{\"modId\":\"dejvax_city_planner\",\"repository\":\"dejviiikk/dejvax-city-planner\",\"releases\":[{\"version\":\"0.4.1-beta\",\"loader\":\"fabric\",\"environment\":\"client\",\"channel\":\"BETA\",\"minecraftVersions\":[\"26.3\"],\"loaderVersions\":[\">=0.20.1\"],\"downloadUrl\":\"https://example.com/update.jar\",\"changelogUrl\":\"https://example.com/changes\"}]}]}";
            context.runOnClient(client->{var checker=new ClientUpdateChecker(config,"0.4.0-beta","26.3","0.20.1",()->{require(!net.minecraft.client.Minecraft.getInstance().isSameThread(),"Update fetch ran on the game thread");count.incrementAndGet();return fixture;});ref.set(checker);checker.joinedWorld();});
            context.waitFor(client->ref.get().session().status()==cz.dejvax.cityplanner.update.UpdateCheckSession.Status.AVAILABLE);
            context.runOnClient(client->{var checker=ref.get();checker.joinedWorld();checker.manualCheck();require(count.get()==1,"Update requests are not throttled");
                require(checker.session().claimNotification(true,true),"First notification missing");require(!checker.session().claimNotification(true,true),"Repeated notification");
                var notice=ClientUpdateChecker.notification(checker.installed(),checker.session().release());var links=new java.util.ArrayList<net.minecraft.network.chat.ClickEvent>();
                notice.visit((style,text)->{if(style.getClickEvent()!=null)links.add(style.getClickEvent());return java.util.Optional.empty();},net.minecraft.network.chat.Style.EMPTY);
                require(links.size()==2&&links.stream().allMatch(link->link instanceof net.minecraft.network.chat.ClickEvent.OpenUrl),"Update links are not clickable HTTPS links");
                client.options.chatLinks().set(true);client.options.chatLinksPrompt().set(true);client.gui.setScreen(new UpdateScreen(null,checker));
            });context.waitTicks(3);context.takeScreenshot("25-update-settings");context.clickScreenButton("cityplanner.update.download");
            context.waitFor(client->client.gui.screen().getClass().getSimpleName().equals("ConfirmLinkScreen"));context.takeScreenshot("26-update-download-confirmation");context.clickScreenButton("gui.no");
            context.waitForScreen(UpdateScreen.class);context.clickScreenButton("cityplanner.update.notifications.on");
            context.runOnClient(client->require(!new cz.dejvax.cityplanner.update.UpdatePreferences(config).enabled(),"Disable update preference did not persist"));
            context.setScreen(()->null);
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
    private void selectMapPoint(ClientGameTestContext context, int column, int row) {
        context.runOnClient(client -> {
            var screen = (PlannerScreen)client.gui.screen();
            double cx = (screen.width-150)/2.0, cy = (screen.height+13)/2.0;
            screen.mouseClicked(new MouseButtonEvent(cx,cy,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0)),false);
            double scale = Math.min((screen.width-174.0)/16,(screen.height-117.0)/16);
            double x = cx+(column+0.5-8)*scale, y = cy+(row+0.5-8)*scale;
            var click = new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
            screen.mouseClicked(click,false); screen.mouseReleased(click);
        });
    }
}
