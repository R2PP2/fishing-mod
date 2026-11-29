package com.example.fishingminigame.net;

import com.example.fishingminigame.FishingMinigame;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Сервер -> клиент: открыть мини-игру. */
public record OpenMinigamePayload(int hits, int maxMisses, float speed, float zoneSize) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenMinigamePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(FishingMinigame.MOD_ID, "open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMinigamePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenMinigamePayload::hits,
            ByteBufCodecs.VAR_INT, OpenMinigamePayload::maxMisses,
            ByteBufCodecs.FLOAT, OpenMinigamePayload::speed,
            ByteBufCodecs.FLOAT, OpenMinigamePayload::zoneSize,
            OpenMinigamePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
