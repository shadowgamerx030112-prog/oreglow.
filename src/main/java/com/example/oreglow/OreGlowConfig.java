package com.example.oreglow;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public final class OreGlowConfig {
    /** Палитра для новых руд и для переключения цвета в настройках (ARGB). */
    public static final int[] PALETTE = {
            0xFFFF3030, 0xFFFF9800, 0xFFFFEB3B, 0xFF4CAF50, 0xFF00E5FF,
            0xFF2962FF, 0xFFD500F9, 0xFFFFFFFF, 0xFF000000, 0xFFFF80AB
    };

    public static final class OreEntry {
        public boolean enabled = true;
        public int color;

        public OreEntry() {
        }

        public OreEntry(int color) {
            this.color = color;
        }
    }

    public static final class Data {
        public boolean highlightEnabled = true;
        public int radius = 32;
        /** Сид мира, введённый игроком (для будущей генерации руд). */
        public String seed = "";
        public Map<String, OreEntry> ores = new TreeMap<>();
    }

    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("oreglow.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Data data = new Data();

    private OreGlowConfig() {
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
                Data loaded = GSON.fromJson(reader, Data.class);
                if (loaded != null) {
                    if (loaded.ores == null) loaded.ores = new TreeMap<>();
                    data = loaded;
                }
            } catch (Exception e) {
                OreGlowClient.LOGGER.warn("Не удалось прочитать oreglow.json, используются значения по умолчанию", e);
            }
        }
        discoverOres();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            OreGlowClient.LOGGER.warn("Не удалось сохранить oreglow.json", e);
        }
    }

    /** Добавляет в конфиг все руды из реестра блоков (включая модовые), которых там ещё нет. */
    public static void discoverOres() {
        for (Block block : Registries.BLOCK) {
            String key = oreKey(Registries.BLOCK.getId(block));
            if (key != null) {
                data.ores.computeIfAbsent(key, k -> new OreEntry(defaultColor(k, data.ores.size())));
            }
        }
    }

    /**
     * Ключ руды: путь блока без префикса deepslate_, чтобы обычная и глубинная версия
     * считались одной рудой (например, diamond_ore и deepslate_diamond_ore -> diamond_ore).
     * Возвращает null, если блок не руда.
     */
    public static String oreKey(Identifier id) {
        String path = id.getPath();
        if (path.startsWith("deepslate_")) {
            path = path.substring("deepslate_".length());
        }
        if (path.endsWith("_ore") || path.equals("ancient_debris")) {
            return path;
        }
        return null;
    }

    private static int defaultColor(String key, int index) {
        return switch (key) {
            case "coal_ore" -> 0xFF606060;
            case "iron_ore" -> 0xFFE0A080;
            case "copper_ore" -> 0xFFE07B39;
            case "gold_ore" -> 0xFFFFD700;
            case "redstone_ore" -> 0xFFFF1010;
            case "lapis_ore" -> 0xFF2F5BFF;
            case "diamond_ore" -> 0xFF00FFFF;
            case "emerald_ore" -> 0xFF00FF40;
            case "nether_quartz_ore" -> 0xFFF2F2F2;
            case "nether_gold_ore" -> 0xFFFF8C00;
            case "ancient_debris" -> 0xFF9C5A3C;
            default -> PALETTE[index % PALETTE.length];
        };
    }
}
