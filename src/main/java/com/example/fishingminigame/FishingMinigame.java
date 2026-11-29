package com.example.fishingminigame;

import com.example.fishingminigame.mixin.BobberDuck;
import com.example.fishingminigame.net.OpenMinigamePayload;
import com.example.fishingminigame.net.ResultPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FishingMinigame implements ModInitializer {
    public static final String MOD_ID = "fishing_minigame";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static Config CONFIG = new Config();

    @Override
    public void onInitialize() {
        CONFIG = Config.load();

        PayloadTypeRegistry.clientboundPlay().register(OpenMinigamePayload.TYPE, OpenMinigamePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ResultPayload.TYPE, ResultPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ResultPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            FishingHook hook = player.fishing;
            if (hook instanceof BobberDuck duck && duck.fm$isActive()) {
                duck.fm$finish(payload.success(), payload.misses());
            }
        });
    }
}
