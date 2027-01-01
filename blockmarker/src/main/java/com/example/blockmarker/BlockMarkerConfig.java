package com.example.blockmarker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class BlockMarkerConfig {
    public static final int DEFAULT_COLOR = 0x66FF0000;
    /** Цвет метки, когда игрок рядом (ARGB). */
    public static final int NEAR_COLOR = 0x4400FF00;
    /** Радиус в блоках, в котором метка становится зелёной. */
    public static final double NEAR_RANGE = 2.0;

    public static final class Marker {
        public int x;
        public int y;
        public int z;
        public int color = DEFAULT_COLOR;
        /** Игрок хоть раз подходил к метке (запоминается). */
        public boolean found;

        public Marker() {
        }

        public Marker(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static final class Data {
        public List<Marker> markers = new ArrayList<>();
    }

    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("blockmarker.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Data data = new Data();

    /** Отмечает метки, к которым игрок подошёл, и сохраняет изменения. */
    public static void updateFound(Vec3d pos) {
        boolean changed = false;
        for (Marker mk : data.markers) {
            if (!mk.found && isNear(mk, pos)) {
                mk.found = true;
                changed = true;
            }
        }
        if (changed) {
            save();
        }
    }

    /** Игрок находится в радиусе метки (расстояние до центра блока). */
    public static boolean isNear(Marker mk, Vec3d pos) {
        double dx = mk.x + 0.5 - pos.x;
        double dy = mk.y + 0.5 - pos.y;
        double dz = mk.z + 0.5 - pos.z;
        return dx * dx + dy * dy + dz * dz <= NEAR_RANGE * NEAR_RANGE;
    }

    private BlockMarkerConfig() {
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
                Data loaded = GSON.fromJson(reader, Data.class);
                if (loaded != null) {
                    if (loaded.markers == null) loaded.markers = new ArrayList<>();
                    data = loaded;
                }
            } catch (Exception e) {
                BlockMarkerClient.LOGGER.warn("Не удалось прочитать blockmarker.json", e);
            }
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            BlockMarkerClient.LOGGER.warn("Не удалось сохранить blockmarker.json", e);
        }
    }
}
