package com.example.blockmarker;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class BlockMarkerClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("blockmarker");

    @Override
    public void onInitializeClient() {
        BlockMarkerConfig.load();

        KeyBinding openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.blockmarker.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                BlockMarkerConfig.updateFound(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()));
            }
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new BlockMarkerScreen(null, 0));
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(BlockMarkerClient::render);
    }

    private static void render(WorldRenderContext ctx) {
        List<BlockMarkerConfig.Marker> markers = BlockMarkerConfig.data.markers;
        if (markers.isEmpty()) {
            return;
        }
        Vec3d cam = ctx.gameRenderer().getCamera().getCameraPos();
        MatrixStack matrices = ctx.matrices();
        VertexConsumerProvider consumers = ctx.consumers();
        VertexConsumer fill = consumers.getBuffer(RenderLayers.debugFilledBox());
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        Matrix4f m = matrices.peek().getPositionMatrix();
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d playerPos = mc.player != null ? new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()) : null;

        for (BlockMarkerConfig.Marker mk : markers) {
            double x0 = mk.x - cam.x;
            double y0 = mk.y - cam.y;
            double z0 = mk.z - cam.z;
            double x1 = x0 + 1;
            double y1 = y0 + 1;
            double z1 = z0 + 1;
            boolean near = playerPos != null && BlockMarkerConfig.isNear(mk, playerPos);
            // Когда игрок стоит внутри блока, заливка закрыла бы весь экран, поэтому рисуем только контур.
            boolean inside = playerPos != null
                    && Math.floor(playerPos.x) == mk.x
                    && Math.floor(playerPos.y) == mk.y
                    && Math.floor(playerPos.z) == mk.z;
            int c = mk.found ? BlockMarkerConfig.NEAR_COLOR : mk.color;

            if (!inside) {
                face(fill, m, c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // низ
                face(fill, m, c, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0); // верх
                face(fill, m, c, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0); // север
                face(fill, m, c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // юг
                face(fill, m, c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // запад
                face(fill, m, c, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1); // восток
            }

            VertexRendering.drawOutline(matrices, lines, VoxelShapes.cuboid(0, 0, 0, 1, 1, 1),
                    x0, y0, z0, 0xFF000000 | (c & 0xFFFFFF), 2f);
        }
    }

    private static void face(VertexConsumer vc, Matrix4f m, int c,
                             double ax, double ay, double az,
                             double bx, double by, double bz,
                             double cx, double cy, double cz,
                             double dx, double dy, double dz) {
        vertex(vc, m, ax, ay, az, c);
        vertex(vc, m, bx, by, bz, c);
        vertex(vc, m, cx, cy, cz, c);
        vertex(vc, m, dx, dy, dz, c);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, double x, double y, double z, int c) {
        vc.vertex(m, (float) x, (float) y, (float) z).color(c);
    }
}
