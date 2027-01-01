package com.example.blockmarker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class BlockMarkerConfig {
    public static final int DEFAULT_COLOR = 0x66FF0000;

    public static final class Marker {
        public int x;
        public int y;
        public int z;
        public int color = DEFAULT_COLOR;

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
