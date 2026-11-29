package com.example.fishingminigame;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Серверный конфиг: config/fishing_minigame.json */
public class Config {
    public boolean enabled = true;
    public int hitsRequired = 3;       // сколько попаданий нужно
    public int maxMisses = 3;          // сколько промахов допустимо
    public float zoneSize = 0.22f;     // размер зелёной зоны (доля полосы)
    public int timeoutSeconds = 20;    // таймаут мини-игры на сервере
    public int perfectBonusXp = 3;     // бонус опыта за игру без промахов

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("fishing_minigame.json");
        try {
            if (Files.exists(path)) {
                Config c = GSON.fromJson(Files.readString(path), Config.class);
                if (c != null) { c.sanitize(); return c; }
            }
            Config c = new Config();
            Files.writeString(path, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            FishingMinigame.LOGGER.warn("Не удалось прочитать конфиг, использую значения по умолчанию", e);
            return new Config();
        }
    }

    private void sanitize() {
        hitsRequired = Math.max(1, Math.min(10, hitsRequired));
        maxMisses = Math.max(1, Math.min(10, maxMisses));
        zoneSize = Math.max(0.08f, Math.min(0.6f, zoneSize));
        timeoutSeconds = Math.max(5, timeoutSeconds);
        perfectBonusXp = Math.max(0, perfectBonusXp);
    }
}
