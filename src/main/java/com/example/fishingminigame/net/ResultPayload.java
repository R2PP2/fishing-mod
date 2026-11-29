package com.example.fishingminigame.net;

import com.example.fishingminigame.FishingMinigame;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Клиент -> сервер: результат мини-игры. */
public record ResultPayload(boolean success, int misses) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ResultPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(FishingMinigame.MOD_ID, "result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResultPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ResultPayload::success,
            ByteBufCodecs.VAR_INT, ResultPayload::misses,
            ResultPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
