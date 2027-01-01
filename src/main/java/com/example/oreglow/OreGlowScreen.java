package com.example.oreglow;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class OreGlowScreen extends Screen {
    private static final int ROWS = 10;
    private static final int ROW_H = 22;
    private static final int TOP = 70;
    private static final int[] RADII = {8, 16, 24, 32, 48};

    private final Screen parent;
    private final int page;
    private final List<String> keys;
    private TextFieldWidget seedField;

    public OreGlowScreen(Screen parent, int page) {
        super(Text.literal("Ore Glow"));
        this.parent = parent;
        this.keys = new ArrayList<>(OreGlowConfig.data.ores.keySet());
        this.page = Math.max(0, Math.min(page, maxPage()));
    }

    private int maxPage() {
        return Math.max(0, (keys.size() - 1) / ROWS);
    }

    @Override
    protected void init() {
        int cx = width / 2;
        OreGlowConfig.Data data = OreGlowConfig.data;

        addDrawableChild(ButtonWidget.builder(highlightLabel(data), b -> {
            data.highlightEnabled = !data.highlightEnabled;
            b.setMessage(highlightLabel(data));
        }).dimensions(cx - 100, 20, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(radiusLabel(data), b -> {
            data.radius = nextRadius(data.radius);
            OreGlowClient.clearColorCache();
            b.setMessage(radiusLabel(data));
        }).dimensions(cx - 100, 44, 200, 20).build());

        int start = page * ROWS;
        for (int i = 0; i < ROWS && start + i < keys.size(); i++) {
            String key = keys.get(start + i);
            OreGlowConfig.OreEntry entry = data.ores.get(key);
            int y = TOP + i * ROW_H;

            addDrawableChild(ButtonWidget.builder(oreLabel(key, entry), b -> {
                entry.enabled = !entry.enabled;
                OreGlowClient.clearColorCache();
                b.setMessage(oreLabel(key, entry));
            }).dimensions(cx - 150, y, 180, 20).build());

            addDrawableChild(ButtonWidget.builder(colorLabel(entry), b -> {
                entry.color = nextColor(entry.color);
                OreGlowClient.clearColorCache();
                b.setMessage(colorLabel(entry));
            }).dimensions(cx + 40, y, 110, 20).build());
        }

        int navY = TOP + ROWS * ROW_H + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> open(page - 1))
                .dimensions(cx - 150, navY, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> open(page + 1))
                .dimensions(cx + 90, navY, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(cx - 60, navY + 30, 120, 20).build());

        seedField = new TextFieldWidget(textRenderer, cx - 100, navY + 56, 200, 20, Text.literal("Сид"));
        seedField.setMaxLength(32);
        seedField.setPlaceholder(Text.literal("Сид мира"));
        seedField.setText(data.seed);
        addDrawableChild(seedField);
    }

    private void syncSeed() {
        if (seedField != null) {
            OreGlowConfig.data.seed = seedField.getText().trim();
        }
    }

    private void open(int newPage) {
        syncSeed();
        MinecraftClient.getInstance().setScreen(new OreGlowScreen(parent, newPage));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, title, cx, 6, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal((page + 1) + " / " + (maxPage() + 1)),
                cx, TOP + ROWS * ROW_H + 12, 0xAAAAAA);
    }

    @Override
    public void close() {
        syncSeed();
        OreGlowConfig.save();
        OreGlowClient.clearColorCache();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static Text highlightLabel(OreGlowConfig.Data data) {
        return Text.literal("Подсветка: " + (data.highlightEnabled ? "вкл" : "выкл"));
    }

    private static Text radiusLabel(OreGlowConfig.Data data) {
        return Text.literal("Радиус: " + data.radius + " блоков");
    }

    private static Text oreLabel(String key, OreGlowConfig.OreEntry entry) {
        return Text.literal((entry.enabled ? "[x] " : "[ ] ") + key);
    }

    private static Text colorLabel(OreGlowConfig.OreEntry entry) {
        return Text.literal(String.format("#%06X", entry.color & 0xFFFFFF));
    }

    private static int nextColor(int current) {
        int[] palette = OreGlowConfig.PALETTE;
        int idx = -1;
        for (int i = 0; i < palette.length; i++) {
            if (palette[i] == current) {
                idx = i;
                break;
            }
        }
        return palette[(idx + 1) % palette.length];
    }

    private static int nextRadius(int current) {
        for (int value : RADII) {
            if (value > current) {
                return value;
            }
        }
        return RADII[0];
    }
}
