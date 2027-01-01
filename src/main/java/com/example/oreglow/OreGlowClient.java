package com.example.oreglow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OreGlowClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("oreglow");

    /** Как часто (в тиках) пересканировать мир вокруг игрока. 20 тиков = 1 секунда. */
    private static final int SCAN_INTERVAL_TICKS = 20;

    /** Блок -> ARGB цвет подсветки; 0 означает «не подсвечивать». */
    private static final Map<Block, Integer> COLOR_CACHE = new HashMap<>();

    private static volatile List<Hit> hits = List.of();

    private record Hit(BlockPos pos, int color) {
    }

    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        OreGlowConfig.load();

        KeyBinding toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.oreglow.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyBinding.Category.MISC));
        KeyBinding settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.oreglow.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                OreGlowConfig.data.highlightEnabled = !OreGlowConfig.data.highlightEnabled;
                OreGlowConfig.save();
            }
            while (settingsKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new OreGlowScreen(null, 0));
                }
            }
            tick(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx ->
                render(ctx.camera().getPos(), ctx.matrixStack(), ctx.consumers()));
    }

    public static void clearColorCache() {
        COLOR_CACHE.clear();
    }

    private void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        PlayerEntity player = client.player;
        if (world == null || player == null || !OreGlowConfig.data.highlightEnabled) {
            hits = List.of();
            return;
        }
        if (++tickCounter < SCAN_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        hits = scan(world, player.getBlockPos(), Math.max(1, OreGlowConfig.data.radius));
    }

    /** Ищет руды только в уже загруженных чанках в кубе вокруг игрока. */
    private static List<Hit> scan(ClientWorld world, BlockPos center, int radius) {
        List<Hit> out = new ArrayList<>();
        BlockPos min = center.add(-radius, -radius, -radius);
        BlockPos max = center.add(radius, radius, radius);
        for (BlockPos pos : BlockPos.iterate(min, max)) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            int color = colorFor(state.getBlock());
            if (color != 0) {
                out.add(new Hit(pos.toImmutable(), color));
            }
        }
        return out;
    }

    private static int colorFor(Block block) {
        Integer cached = COLOR_CACHE.get(block);
        if (cached == null) {
            String key = OreGlowConfig.oreKey(Registries.BLOCK.getId(block));
            OreGlowConfig.OreEntry entry = key == null ? null : OreGlowConfig.data.ores.get(key);
            cached = (entry != null && entry.enabled) ? entry.color : 0;
            COLOR_CACHE.put(block, cached);
        }
        return cached;
    }

    private static void render(Vec3d cam, MatrixStack matrices, VertexConsumerProvider consumers) {
        List<Hit> list = hits;
        if (list.isEmpty()) {
            return;
        }
        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());
        MatrixStack.Entry entry = matrices.peek();
        for (Hit hit : list) {
            BlockPos p = hit.pos();
            Box box = new Box(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1)
                    .expand(0.003)
                    .offset(-cam.x, -cam.y, -cam.z);
            int c = hit.color();
            VertexRendering.drawBox(entry, lines, box,
                    ((c >> 16) & 0xFF) / 255f,
                    ((c >> 8) & 0xFF) / 255f,
                    (c & 0xFF) / 255f,
                    1f);
        }
    }
}
