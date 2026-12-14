package com.example.sprinthud.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class SprintHudRenderer {
    public static final String TEXT = "Sprint Toggled";
    public static final String[] COLOR_NAMES = {"Weiss", "Gelb", "Gruen", "Aqua", "Rot", "Pink"};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFFF55, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFFF55FF};
    private static final int PADDING = 3;

    private SprintHudRenderer() {
    }

    /** Breite des Kastens in GUI-Pixeln, inklusive Skalierung. */
    public static float width() {
        Font font = Minecraft.getInstance().font;
        return (font.width(TEXT) + 2 * PADDING) * SprintHudClient.config.scale;
    }

    public static float height() {
        Font font = Minecraft.getInstance().font;
        return (font.lineHeight + 2 * PADDING) * SprintHudClient.config.scale;
    }

    public static float left(int screenWidth) {
        return (float) (SprintHudClient.config.x * Math.max(0, screenWidth - width()));
    }

    public static float top(int screenHeight) {
        return (float) (SprintHudClient.config.y * Math.max(0, screenHeight - height()));
    }

    public static void draw(GuiGraphics graphics) {
        SprintHudConfig config = SprintHudClient.config;
        Font font = Minecraft.getInstance().font;

        graphics.pose().pushMatrix();
        graphics.pose().translate(left(graphics.guiWidth()), top(graphics.guiHeight()));
        graphics.pose().scale(config.scale, config.scale);
        if (config.background) {
            graphics.fill(0, 0, font.width(TEXT) + 2 * PADDING, font.lineHeight + 2 * PADDING, 0x80000000);
        }
        int color = COLORS[Math.floorMod(config.colorIndex, COLORS.length)];
        graphics.drawString(font, TEXT, PADDING, PADDING, color, config.shadow);
        graphics.pose().popMatrix();
    }
}
