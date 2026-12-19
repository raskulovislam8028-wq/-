package dev.hexlite;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;

public class HexLiteClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        StaffItem.clientOpenScreen = () -> MinecraftClient.getInstance().setScreen(new CastScreen());
        GuideBookItem.clientOpenBook = volume ->
                MinecraftClient.getInstance().setScreen(new BookScreen(volume));
    }
}
