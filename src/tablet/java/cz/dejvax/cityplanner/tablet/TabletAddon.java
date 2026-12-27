package cz.dejvax.cityplanner.tablet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Optional shared registry, deliberately independent of client planning and world editing. */
public final class TabletAddon implements ModInitializer {
    public static Item TABLET;
    public static CreativeModeTab TAB;
    public static java.util.function.BooleanSupplier available=()->true;
    public record Availability() implements CustomPacketPayload {
        public static final Type<Availability> TYPE=new Type<>(id("availability"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Availability> CODEC=StreamCodec.unit(new Availability());
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath("dejvax_city_planner_tablet",path); }
    @Override public void onInitialize() {
        var key=ResourceKey.create(Registries.ITEM,id("planning_tablet"));
        TABLET=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)));
        PayloadTypeRegistry.serverboundPlay().register(Availability.TYPE,Availability.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Availability.TYPE,(payload,context)->{});
        TAB=Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("planner"),FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dejvax_city_planner"))
                .icon(()->TABLET.getDefaultInstance()).displayItems((parameters,output)->{if(available.getAsBoolean())output.accept(TABLET);}).build());
    }
}
