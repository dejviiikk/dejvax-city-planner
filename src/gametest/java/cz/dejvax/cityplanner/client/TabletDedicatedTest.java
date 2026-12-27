package cz.dejvax.cityplanner.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import com.mojang.blaze3d.platform.InputConstants;

/** Starts a real dedicated server to verify registry synchronization and the capability-gated item. */
public final class TabletDedicatedTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context){
        if(!FabricLoader.getInstance().isModLoaded("dejvax_city_planner_tablet"))return;
        try(var server=context.worldBuilder().createServer();var connection=server.connect()){
            connection.waitForChunksDownload();var id=Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","planning_tablet");
            server.runOnServer(instance->{
                if(!BuiltInRegistries.ITEM.containsKey(id))throw new AssertionError("Tablet missing on dedicated server");
                connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND,BuiltInRegistries.ITEM.getValue(id).getDefaultInstance());
            });
            connection.waitForClientboundPackets();
            context.waitFor(client->client.player.getMainHandItem().getItem()==BuiltInRegistries.ITEM.getValue(id)&&ClientPlayNetworking.canSend(Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet","availability")));
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);context.waitForScreen(TabletScreen.class);context.takeScreenshot("27-dedicated-tablet");context.setScreen(()->null);
        }
    }
}
