package com.example.blockmarker;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class BlockMarkerScreen extends Screen {
    private static final int ROWS = 8;
    private static final int ROW_H = 22;
    private static final int TOP = 60;

    private final Screen parent;
    private final int page;
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget zField;

    public BlockMarkerScreen(Screen parent, int page) {
        super(Text.literal("Block Marker"));
        this.parent = parent;
        this.page = Math.max(0, Math.min(page, maxPage()));
    }

    private int maxPage() {
        return Math.max(0, (BlockMarkerConfig.data.markers.size() - 1) / ROWS);
    }

    @Override
    protected void init() {
        int cx = width / 2;
        List<BlockMarkerConfig.Marker> markers = BlockMarkerConfig.data.markers;

        xField = field(cx - 150, 30, "X");
        yField = field(cx - 75, 30, "Y");
        zField = field(cx, 30, "Z");

        addDrawableChild(ButtonWidget.builder(Text.literal("Добавить"), b -> addFromFields())
                .dimensions(cx + 80, 30, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Здесь"), b -> addHere())
                .dimensions(cx + 155, 30, 60, 20).build());

        int start = page * ROWS;
        for (int i = 0; i < ROWS && start + i < markers.size(); i++) {
            int idx = start + i;
            int y = TOP + i * ROW_H;
            addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> remove(idx))
                    .dimensions(cx + 120, y, 20, 20).build());
        }

        int navY = TOP + ROWS * ROW_H + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> open(page - 1))
                .dimensions(cx - 150, navY, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> open(page + 1))
                .dimensions(cx + 90, navY, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(cx - 60, navY + 30, 120, 20).build());
    }

    private TextFieldWidget field(int x, int y, String label) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, 70, 20, Text.literal(label));
        f.setMaxLength(10);
        f.setPlaceholder(Text.literal(label));
        addDrawableChild(f);
        return f;
    }

    private void addFromFields() {
        try {
            int x = Integer.parseInt(xField.getText().trim());
            int y = Integer.parseInt(yField.getText().trim());
            int z = Integer.parseInt(zField.getText().trim());
            BlockMarkerConfig.data.markers.add(new BlockMarkerConfig.Marker(x, y, z));
            BlockMarkerConfig.save();
            open(maxPage());
        } catch (NumberFormatException ignored) {
            // Введены не целые числа, ничего не добавляем.
        }
    }

    private void addHere() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        BlockPos p = mc.player.getBlockPos();
        BlockMarkerConfig.data.markers.add(new BlockMarkerConfig.Marker(p.getX(), p.getY(), p.getZ()));
        BlockMarkerConfig.save();
        open(maxPage());
    }

    private void remove(int index) {
        BlockMarkerConfig.data.markers.remove(index);
        BlockMarkerConfig.save();
        open(Math.min(page, maxPage()));
    }

    private void open(int newPage) {
        MinecraftClient.getInstance().setScreen(new BlockMarkerScreen(parent, newPage));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, title, cx, 6, 0xFFFFFF);

        List<BlockMarkerConfig.Marker> markers = BlockMarkerConfig.data.markers;
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d playerPos = mc.player != null ? new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()) : null;
        int start = page * ROWS;
        for (int i = 0; i < ROWS && start + i < markers.size(); i++) {
            BlockMarkerConfig.Marker mk = markers.get(start + i);
            int y = TOP + i * ROW_H;
            boolean near = playerPos != null && BlockMarkerConfig.isNear(mk, playerPos);
            int color = near ? 0x55FF55 : 0xFFFFFF;
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal(mk.x + ", " + mk.y + ", " + mk.z), cx - 150, y + 6, color);
        }

        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal((page + 1) + " / " + (maxPage() + 1) + "   маркеров: " + markers.size()),
                cx, TOP + ROWS * ROW_H + 12, 0xAAAAAA);
    }

    @Override
    public void close() {
        BlockMarkerConfig.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
