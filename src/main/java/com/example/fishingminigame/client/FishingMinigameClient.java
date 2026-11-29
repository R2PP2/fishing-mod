package com.example.fishingminigame.client;

import com.example.fishingminigame.net.OpenMinigamePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class FishingMinigameClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(OpenMinigamePayload.TYPE, (payload, context) ->
                context.client().gui.setScreen(new MinigameScreen(payload)));
    }
}
