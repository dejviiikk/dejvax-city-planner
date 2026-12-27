package cz.dejvax.cityplanner.tablet;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class TabletClient implements ClientModInitializer {
    @Override public void onInitializeClient(){
        TabletAddon.available=()->Minecraft.getInstance().level!=null&&ClientPlayNetworking.canSend(TabletAddon.Availability.TYPE);
    }
}
