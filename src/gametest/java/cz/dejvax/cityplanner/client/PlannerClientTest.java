package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.Texts;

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
            context.clickScreenButton("cityplanner.ui.analyze");
            context.runOnClient(client -> {
                var app=CityPlannerClient.INSTANCE;var bounds=app.survey().bounds;var pos=client.player.blockPosition();
                require(bounds.width()==512 && bounds.depth()==512,"Default area is not 512 by 512");
                require(bounds.minX()==pos.getX()-256 && bounds.minZ()==pos.getZ()-256,"Default area is not centered on player");
                app.job.cancel();
            });
            context.clickScreenButton("⚙");context.waitForScreen(TabletSettingsScreen.class);
            context.takeScreenshot("32-simple-settings");
            context.clickScreenButton("cityplanner.ui.advanced");context.waitForScreen(PlannerScreen.class);
            context.clickScreenButton("cityplanner.tablet.menu");context.waitForScreen(TabletSettingsScreen.class);
            context.clickScreenButton("cityplanner.tablet.palette");context.waitForScreen(PaletteScreen.class);
            context.takeScreenshot("21-block-palettes");context.clickScreenButton("gui.back");
            context.clickScreenButton("cityplanner.ui.advanced");
            context.waitForScreen(PlannerScreen.class);
            context.clickScreenButton(Texts.get("cityplanner.legacy.017")); context.waitForScreen(ScanSetupScreen.class);
            context.takeScreenshot("01-scan-setup"); context.clickScreenButton(Texts.get("cityplanner.legacy.083"));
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
            verifySimpleMap(context,singleplayer,x0,z0);
            context.clickScreenButton(Texts.get("cityplanner.legacy.029")); context.waitForScreen(ObjectDetailScreen.class);
            context.takeScreenshot("03-object-detail"); context.clickScreenButton(Texts.get("cityplanner.legacy.094"));
            context.clickScreenButton(Texts.get("cityplanner.legacy.029")); context.clickScreenButton(Texts.get("cityplanner.legacy.096"));
            context.clickScreenButton(Texts.get("cityplanner.legacy.024")); context.waitForScreen(LayersScreen.class);
            context.takeScreenshot("04-layers"); context.clickScreenButton(Texts.get("cityplanner.legacy.088"));
            context.clickScreenButton(Texts.get("cityplanner.legacy.021")); context.waitFor(client -> !CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton(Texts.get("cityplanner.legacy.022")); context.waitForScreen(SurveyLibraryScreen.class);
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
            context.clickScreenButton(Texts.get("cityplanner.legacy.134")); context.waitForScreen(RoadPlanningScreen.class);
            context.takeScreenshot("07-road-network");
            context.clickScreenButton(Texts.get("cityplanner.legacy.136")); context.waitForScreen(NetworkDetailsScreen.class);
            context.takeScreenshot("08-network-places"); context.clickScreenButton(Texts.get("cityplanner.legacy.083"));
            context.clickScreenButton(Texts.get("cityplanner.legacy.137")); context.waitForScreen(PlanningSettingsScreen.class);
            context.runOnClient(client -> {
                var boxes = client.gui.screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox)
                        .map(c -> (net.minecraft.client.gui.components.EditBox)c).toList();
                boxes.get(1).setValue("1");
            });
            context.takeScreenshot("09-road-settings"); context.clickScreenButton(Texts.get("cityplanner.legacy.169"));
            context.clickScreenButton(Texts.get("cityplanner.legacy.138")); context.waitForScreen(PlannerScreen.class); context.waitTicks(2);
            selectMapPoint(context, 5, 5);
            context.waitForScreen(RoadPlanningScreen.class); context.clickScreenButton(Texts.get("cityplanner.legacy.139")); context.waitTicks(2);
            selectMapPoint(context, 10, 11);
            context.waitForScreen(RoadPlanningScreen.class); context.clickScreenButton(Texts.get("cityplanner.legacy.140"));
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
            context.clickScreenButton(Texts.get("cityplanner.legacy.141")+"0)");context.waitForScreen(PlannerScreen.class);context.waitTicks(2);selectMapPoint(context,5,10);
            context.waitForScreen(RoadPlanningScreen.class);context.clickScreenButton(Texts.get("cityplanner.legacy.140"));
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
            context.clickScreenButton(Texts.get("cityplanner.legacy.285")); context.waitForScreen(PlannerScreen.class); context.waitTicks(6);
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
            context.clickScreenButton("cityplanner.tablet.menu");context.waitForScreen(TabletSettingsScreen.class);context.clickScreenButton("cityplanner.tablet.approved");
            context.waitForScreen(ApprovedPlansScreen.class);context.waitFor(client->!CityPlannerClient.INSTANCE.busy);context.waitTicks(2);context.takeScreenshot("22-approved-history");
            context.clickScreenButton("gui.back");context.clickScreenButton("cityplanner.ui.back_map");
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null);
            context.clickScreenButton(Texts.get("cityplanner.legacy.028"));context.waitForScreen(OptimizationScreen.class);
            context.takeScreenshot("13-city-optimization");
            context.clickScreenButton(Texts.get("cityplanner.legacy.187"));context.waitForScreen(OptimizationRulesScreen.class);
            context.takeScreenshot("14-optimization-rules");context.clickScreenButton(Texts.get("cityplanner.legacy.202"));
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy());
            context.clickScreenButton(Texts.get("cityplanner.legacy.189"));context.waitForScreen(TrafficAnnotationScreen.class);
            context.runOnClient(client->{
                var boxes=client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).toList();
                boxes.get(0).setValue(""+x0);boxes.get(1).setValue(""+z0);boxes.get(2).setValue(""+(x0+15));boxes.get(3).setValue(""+(z0+3));
            });
            context.clickScreenButton(Texts.get("cityplanner.legacy.210")+Texts.get("cityplanner.legacy.211"));
            context.takeScreenshot("15-one-way-annotation");context.clickScreenButton(Texts.get("cityplanner.legacy.216"));
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null);
            // Ranked/deduplicated reports may prefer a direction fix over an overlapping access link.
            context.runOnClient(client->require(!CityPlannerClient.INSTANCE.optimization.report.proposals().isEmpty(),"Annotated fixture has no verified proposal"));
            String problemLabel=context.computeOnClient(client->Texts.label(CityPlannerClient.INSTANCE.optimization.report.proposals().getFirst().problem().label));
            context.waitFor(client->client.gui.screen().children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.active&&b.getMessage().getString().startsWith(problemLabel)));
            String proposalButton=context.computeOnClient(client->client.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button)
                    .map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).filter(label->label.startsWith(problemLabel)).findFirst().orElseThrow());
            context.clickScreenButton(proposalButton);context.waitForScreen(ProposalDetailScreen.class);
            context.waitFor(client->!CityPlannerClient.INSTANCE.optimization.busy());
            context.runOnClient(client->{var preview=CityPlannerClient.INSTANCE.optimization.preview;require(preview!=null,"Missing proposal preview: "+CityPlannerClient.INSTANCE.optimization.status);require(preview.feasible(),preview.limitation());require(preview.impact().buildings()==0,"Access proposal touches building");});
            context.waitTicks(2);context.takeScreenshot("16-proposal-detail");
            context.clickScreenButton(Texts.get("cityplanner.legacy.246"));context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton(Texts.get("cityplanner.legacy.241"));context.clickScreenButton(Texts.get("cityplanner.legacy.148"));context.waitForScreen(PlannerScreen.class);context.waitTicks(6);
            context.takeScreenshot("17-city-after-map");context.setScreen(()->null);
            context.waitFor(client->OptimizationPreview.lastRenderedCells>0);context.takeScreenshot("18-city-after-world");
            context.runOnClient(client->CityPlannerClient.INSTANCE.optimization.after=false);context.waitTicks(3);
            context.takeScreenshot("19-city-before-world");
            context.runOnClient(client->{CityPlannerClient.INSTANCE.optimization.visible=false;require(CityPlannerClient.INSTANCE.survey().roadDirections[0]==1,"Traffic annotation changed during preview");});
            context.waitTicks(3);context.runOnClient(client->require(OptimizationPreview.lastRenderedCells==0,"Optimization preview did not hide"));
            context.setScreen(PlannerScreen::new);context.clickScreenButton(Texts.get("cityplanner.legacy.021"));context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
            context.clickScreenButton(Texts.get("cityplanner.legacy.022"));context.waitForScreen(SurveyLibraryScreen.class);context.waitFor(client->!CityPlannerClient.INSTANCE.busy);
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
            context.runOnClient(client -> require(CityPlannerClient.INSTANCE.survey().sampledCells()==0,"Unloaded chunk fabricated coverage"));
            var partial = context.computeOnClient(client -> CityPlannerClient.INSTANCE.survey());
            context.setScreen(TabletScreen::new); context.waitTicks(6); context.takeScreenshot("34-incomplete-coverage");
            context.getInput().resizeWindow(1920,1080);
            for(int scale:new int[]{2,3,4}) {
                context.runOnClient(client->{client.options.guiScale().set(scale);client.resizeGui();client.gui.setScreen(new TabletScreen());});
                context.waitTicks(6);context.takeScreenshot("34-incomplete-gui-scale-"+scale);
            }
            context.getInput().resizeWindow(1280,720);
            context.runOnClient(client->{client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(new TabletScreen());});
            context.clickScreenButton("cityplanner.ui.continue");
            context.waitFor(client -> CityPlannerClient.INSTANCE.job.state()==ScanJob.State.COMPLETE);
            context.runOnClient(client -> require(CityPlannerClient.INSTANCE.survey().sampledCells()==0,"Unavailable retry fabricated coverage"));
            context.getInput().pressKey(InputConstants.KEY_ESCAPE); context.waitForScreen(null);
            singleplayer.getServer().runCommand("tp @a "+(x0+2056)+" 110 "+(z0+8));
            singleplayer.getConnection().waitForClientboundPackets();
            context.waitFor(client -> CityPlannerClient.INSTANCE.job.state()==ScanJob.State.COMPLETE && CityPlannerClient.INSTANCE.survey().sampledCells()==256,1200);
            context.runOnClient(client -> require(CityPlannerClient.INSTANCE.survey()==partial,"Exploration replaced the survey"));
            context.setScreen(TabletScreen::new); context.waitTicks(6);context.takeScreenshot("35-exploration-complete");
            context.setScreen(PlannerScreen::new);
            context.clickScreenButton(Texts.get("cityplanner.legacy.023")); context.waitForScreen(MissingChunksScreen.class);
            context.clickScreenButton("Export CSV"); context.waitFor(client -> !CityPlannerClient.INSTANCE.busy);
            context.takeScreenshot("06-missing-chunks");
            context.setScreen(() -> null);
        }
        verifyUpdates(context);
    }
    private void verifySimpleMap(ClientGameTestContext context,net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world,int x0,int z0) {
        var editor=context.computeOnClient(client -> (PlannerScreen)client.gui.screen());
        context.getInput().resizeWindow(1920,1080);
        for(int scale : new int[]{2,3,4}) {
            context.runOnClient(client -> { client.options.guiScale().set(scale); client.resizeGui(); client.gui.setScreen(new TabletScreen()); });
            context.waitTicks(8);
            context.runOnClient(client -> {
                var screen=(TabletScreen)client.gui.screen();
                require(!screen.advanced,"Simple map opened expert mode");
                for(var child:screen.children()) if(child instanceof net.minecraft.client.gui.components.Button b) {
                    require(b.getX()>=0 && b.getY()>=0 && b.getX()+b.getWidth()<=screen.width && b.getY()+b.getHeight()<=screen.height,"Button outside GUI bounds");
                }
                double x=(screen.width-150)/2.0,y=(screen.height+13)/2.0;
                require(screen.mouseScrolled(x,y,0,1),"Simple map zoom failed");
                var down=new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
                screen.mouseClicked(down,false);screen.mouseDragged(new MouseButtonEvent(x+12,y+8,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0)),12,8);screen.mouseReleased(down);
                screen.mouseClicked(new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0)),false);
            });
            context.takeScreenshot("30-map-gui-scale-"+scale);
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);context.waitForScreen(null);
            context.getInput().pressKey(InputConstants.KEY_M);context.waitForScreen(TabletScreen.class);
        }
        var reload=context.computeOnClient(client->{client.getLanguageManager().setSelected("cs_cz");client.options.languageCode="cs_cz";return client.reloadResourcePacks();});
        context.waitFor(client->reload.isDone() && client.gui.overlay()==null,1200);reload.join();context.setScreen(TabletScreen::new);context.waitTicks(6);
        context.takeScreenshot("31-map-czech-scale-4");
        var english=context.computeOnClient(client->{client.getLanguageManager().setSelected("en_us");client.options.languageCode="en_us";return client.reloadResourcePacks();});
        context.waitFor(client->english.isDone() && client.gui.overlay()==null,1200);english.join();context.setScreen(TabletScreen::new);
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("tp @a "+(x0+8)+" 119 "+(z0+22)+" 180 55");
        world.getConnection().waitForClientboundPackets();context.waitTicks(10);
        context.waitFor(client->CityPlannerClient.INSTANCE.optimization.report!=null&&!CityPlannerClient.INSTANCE.optimization.busy());
        context.waitTicks(6);
        String recommendation=context.computeOnClient(client->client.gui.screen().children().stream()
            .filter(c->c instanceof net.minecraft.client.gui.components.Button b && b.active && b.getY()>=141)
            .map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).findFirst().orElseThrow());
        context.clickScreenButton(recommendation);context.waitForScreen(null);
        context.waitFor(client->CityPlannerClient.INSTANCE.optimization.preview!=null&&!CityPlannerClient.INSTANCE.optimization.busy());
        context.runOnClient(client->require(CityPlannerClient.INSTANCE.optimization.visible&&CityPlannerClient.INSTANCE.optimization.after,"One-click recommendation failed"));
        context.waitFor(client->OptimizationPreview.lastRenderedCells>0);
        context.takeScreenshot("33-one-click-world-highlight");
        context.getInput().pressKey(InputConstants.KEY_M);context.waitForScreen(TabletScreen.class);context.waitTicks(6);
        context.takeScreenshot("36-suggested-route-on-map");
        context.clickScreenButton("cityplanner.ui.hide_highlight");
        context.runOnClient(client->require(!CityPlannerClient.INSTANCE.optimization.visible,"Hide highlight action failed"));
        context.getInput().resizeWindow(1280,720);
        context.runOnClient(client->{client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(editor);});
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
