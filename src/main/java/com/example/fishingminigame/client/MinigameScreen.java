package com.example.fishingminigame.client;

import com.example.fishingminigame.net.OpenMinigamePayload;
import com.example.fishingminigame.net.ResultPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class MinigameScreen extends Screen {
    private static final int BAR_W = 220, BAR_H = 22;

    private final int hitsNeeded, maxMisses;
    private float speed, zoneSize, zoneStart;
    private float pos = 0f, prevPos = 0f;
    private int dir = 1, hits = 0, misses = 0, flash = 0;
    private boolean flashGood, sent;

    public MinigameScreen(OpenMinigamePayload p) {
        super(Component.translatable("screen.fishing_minigame.title"));
        this.hitsNeeded = p.hits();
        this.maxMisses = p.maxMisses();
        this.speed = p.speed();
        this.zoneSize = p.zoneSize();
        newZone();
    }

    private void newZone() {
        zoneStart = (float) (Math.random() * (1.0 - zoneSize));
    }

    @Override
    public boolean isPauseScreen() { return false; } // в мультиплеере и так не пауза

    @Override
    public void tick() {
        prevPos = pos;
        pos += dir * speed * 0.025f;
        if (pos >= 1f) { pos = 1f; dir = -1; }
        if (pos <= 0f) { pos = 0f; dir = 1; }
        if (flash > 0) flash--;
    }

    private void attempt() {
        if (sent) return;
        boolean hit = pos >= zoneStart && pos <= zoneStart + zoneSize;
        flash = 6;
        flashGood = hit;
        if (hit) {
            hits++;
            zoneSize = Math.max(0.07f, zoneSize * 0.92f);
            speed *= 1.1f;
            newZone();
            play(SoundEvents.EXPERIENCE_ORB_PICKUP);
        } else {
            misses++;
            play(SoundEvents.VILLAGER_NO);
        }
        if (hits >= hitsNeeded) finish(true);
        else if (misses >= maxMisses) finish(false);
    }

    private void play(SoundEvent sound) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f));
    }

    private void finish(boolean success) {
        if (sent) return;
        sent = true;
        ClientPlayNetworking.send(new ResultPayload(success, misses));
        onClose();
    }

    @Override
    public void onClose() {
        if (!sent) { // закрыли по ESC — рыба сорвалась
            sent = true;
            ClientPlayNetworking.send(new ResultPayload(false, 99));
        }
        super.onClose();
    }

    // В 26.3 ввод идёт через SDL, а коды кнопок поменялись: не хардкодим значения,
    // а берём клавиши из InputConstants, и принимаем любую кнопку мыши.
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        attempt();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_SPACE) { attempt(); return true; }
        return super.keyPressed(event);
    }

    private void centered(GuiGraphicsExtractor g, Component text, int cx, int y, int color) {
        g.text(this.font, text, cx - this.font.width(text) / 2, y, color, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int cx = width / 2, cy = height / 2;
        int x0 = cx - BAR_W / 2, y0 = cy - BAR_H / 2;

        centered(g, title, cx, y0 - 34, 0xFFFFFFFF);
        centered(g, Component.translatable("screen.fishing_minigame.hint"), cx, y0 - 20, 0xFFAAAAAA);

        // рамка и фон
        int border = flash > 0 ? (flashGood ? 0xFF55FF55 : 0xFFFF5555) : 0xFF000000;
        g.fill(x0 - 2, y0 - 2, x0 + BAR_W + 2, y0 + BAR_H + 2, border);
        g.fill(x0, y0, x0 + BAR_W, y0 + BAR_H, 0xFF2B3A55);

        // зелёная зона
        int zx = x0 + Math.round(zoneStart * BAR_W);
        g.fill(zx, y0, zx + Math.round(zoneSize * BAR_W), y0 + BAR_H, 0xFF3FBF4F);

        // маркер (интерполяция между тиками)
        float shown = prevPos + (pos - prevPos) * delta;
        int mx = x0 + Math.round(shown * BAR_W);
        g.fill(mx - 2, y0 - 4, mx + 2, y0 + BAR_H + 4, 0xFFFFD84A);

        centered(g, Component.translatable("screen.fishing_minigame.progress", hits, hitsNeeded, misses, maxMisses),
                cx, y0 + BAR_H + 12, 0xFFFFFFFF);
    }
}
