package com.example.fishingminigame.mixin;

import com.example.fishingminigame.FishingMinigame;
import com.example.fishingminigame.net.OpenMinigamePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Единственный миксин мода. Лут и логику клёва мы НЕ трогаем:
 * при подсечке откладываем ванильный retrieve(), а после мини-игры вызываем его как обычно.
 * Поэтому лут-таблицы, Удача моря, Приманка и моды на лут продолжают работать.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin implements BobberDuck {
    @Shadow private int nibble;
    @Shadow public abstract Player getPlayerOwner();

    @Unique private boolean fm$active;
    @Unique private boolean fm$bypass;
    @Unique private int fm$ticks;

    @Inject(method = "retrieve", at = @At("HEAD"), cancellable = true)
    private void fm$onRetrieve(ItemStack rod, CallbackInfoReturnable<Integer> cir) {
        if (fm$bypass) return;
        FishingHook self = (FishingHook) (Object) this;
        if (self.level().isClientSide()) return;

        if (fm$active) { // мини-игра уже идёт — игнорируем повторные клики удочкой
            cir.setReturnValue(0);
            return;
        }
        if (nibble <= 0 || !FishingMinigame.CONFIG.enabled) return; // не клюёт — ваниль

        // Только настоящие игроки (фейк-игроки автоматизации работают как в ванили)
        if (!(getPlayerOwner() instanceof ServerPlayer player)
                || player.getClass() != ServerPlayer.class) return;
        // Клиент без мода — ванильное поведение
        if (!ServerPlayNetworking.canSend(player, OpenMinigamePayload.TYPE)) return;

        var cfg = FishingMinigame.CONFIG;
        float speed = 0.8f + player.getRandom().nextFloat() * 0.6f;
        fm$active = true;
        fm$ticks = 0;
        ServerPlayNetworking.send(player, new OpenMinigamePayload(cfg.hitsRequired, cfg.maxMisses, speed, cfg.zoneSize));
        cir.setReturnValue(0);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void fm$onTick(CallbackInfo ci) {
        if (!fm$active) return;
        nibble = Math.max(nibble, 40); // рыба «держится» на крючке
        fm$ticks++;
        if (fm$ticks > FishingMinigame.CONFIG.timeoutSeconds * 20) {
            fm$finish(false, 99);
        }
    }

    @Override
    public boolean fm$isActive() { return fm$active; }

    @Override
    public void fm$finish(boolean success, int misses) {
        if (!fm$active) return;
        fm$active = false;
        FishingHook self = (FishingHook) (Object) this;
        var cfg = FishingMinigame.CONFIG;

        if (!(getPlayerOwner() instanceof ServerPlayer player)) {
            self.discard();
            return;
        }

        // Защита от подделки пакета: слишком быстро пройти нельзя
        boolean ok = success && fm$ticks >= cfg.hitsRequired * 4;

        if (ok) {
            InteractionHand hand = player.getMainHandItem().getItem() instanceof FishingRodItem ? InteractionHand.MAIN_HAND
                    : player.getOffhandItem().getItem() instanceof FishingRodItem ? InteractionHand.OFF_HAND : null;
            ItemStack rod = player.getItemInHand(hand != null ? hand : InteractionHand.MAIN_HAND);

            int damage;
            fm$bypass = true;
            try {
                damage = self.retrieve(rod); // обычная ванильная добыча лута
            } finally {
                fm$bypass = false;
            }
            if (hand != null) {
                rod.hurtAndBreak(damage, player,
                        hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            if (misses == 0 && cfg.perfectBonusXp > 0 && player.level() instanceof ServerLevel sl) {
                ExperienceOrb.award(sl, player.position(), cfg.perfectBonusXp);
            }
        } else {
            player.sendSystemMessage(Component.translatable("message.fishing_minigame.escaped"), true);
            self.discard();
        }
    }
}
