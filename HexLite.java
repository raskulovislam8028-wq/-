package dev.hexlite;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class HexLite implements ModInitializer {
    public static final String MOD_ID = "hexlite";
    public static Item STAFF;

    @Override
    public void onInitialize() {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "staff"));
        STAFF = Registry.register(Registries.ITEM, key,
                new StaffItem(new Item.Settings().registryKey(key).maxCount(1)));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(STAFF));

        PayloadTypeRegistry.playC2S().register(CastPayload.ID, CastPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CastPayload.ID,
                (payload, context) -> Cast.handle(context.server(), context.player(), payload));
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> Cast.forget(handler.getPlayer().getUuid()));
    }
}
