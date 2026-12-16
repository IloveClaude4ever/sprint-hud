package com.example.sprinthud.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class SprintHudEditScreen extends Screen {
    private final Screen parent;
    private boolean dragging;
    private double grabX;
    private double grabY;

    public SprintHudEditScreen() {
        this(null);
    }

    /** parent: der Bildschirm, zu dem "Fertig" zurueckkehrt (z. B. Mod Menu). */
    public SprintHudEditScreen(Screen parent) {
        super(Component.translatable("screen.sprint-hud.title"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    protected void init() {
        SprintHudConfig config = SprintHudClient.config;
        int left = width / 2 - 75;
        int top = height / 2 - 55;

        addRenderableWidget(Button.builder(Component.literal("Kleiner"), b -> resize(-0.1f))
                .bounds(left, top, 73, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Groesser"), b -> resize(0.1f))
                .bounds(left + 77, top, 73, 20).build());
        addRenderableWidget(Button.builder(colorLabel(), b -> {
            config.colorIndex = (config.colorIndex + 1) % SprintHudRenderer.COLOR_NAMES.length;
            b.setMessage(colorLabel());
        }).bounds(left, top + 24, 150, 20).build());
        addRenderableWidget(Button.builder(onOff("Hintergrund", config.background), b -> {
            config.background = !config.background;
            b.setMessage(onOff("Hintergrund", config.background));
        }).bounds(left, top + 48, 150, 20).build());
        addRenderableWidget(Button.builder(onOff("Schatten", config.shadow), b -> {
            config.shadow = !config.shadow;
            b.setMessage(onOff("Schatten", config.shadow));
        }).bounds(left, top + 72, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Zuruecksetzen"), b -> {
            SprintHudClient.config = new SprintHudConfig();
            rebuildWidgets();
        }).bounds(left, top + 96, 73, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(left + 77, top + 96, 73, 20).build());
    }

    private static Component colorLabel() {
        int index = Math.floorMod(SprintHudClient.config.colorIndex, SprintHudRenderer.COLOR_NAMES.length);
        return Component.literal("Farbe: " + SprintHudRenderer.COLOR_NAMES[index]);
    }

    private static Component onOff(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "An" : "Aus"));
    }

    private static void resize(float step) {
        SprintHudClient.config.scale = Mth.clamp(SprintHudClient.config.scale + step, 0.5f, 5.0f);
    }

    /** Nur leicht abdunkeln, damit man das Spiel dahinter sieht. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "Anzeige mit der Maus ziehen, Mausrad aendert die Groesse",
                width / 2, height / 2 - 72, 0xFFFFFFFF);
        SprintHudRenderer.draw(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        float left = SprintHudRenderer.left(width);
        float top = SprintHudRenderer.top(height);
        if (event.button() == 0
                && event.x() >= left && event.x() <= left + SprintHudRenderer.width()
                && event.y() >= top && event.y() <= top + SprintHudRenderer.height()) {
            dragging = true;
            grabX = event.x() - left;
            grabY = event.y() - top;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!dragging) return super.mouseDragged(event, dragX, dragY);
        double freeX = width - SprintHudRenderer.width();
        double freeY = height - SprintHudRenderer.height();
        if (freeX > 0) SprintHudClient.config.x = Mth.clamp((event.x() - grabX) / freeX, 0.0, 1.0);
        if (freeY > 0) SprintHudClient.config.y = Mth.clamp((event.y() - grabY) / freeY, 0.0, 1.0);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        resize((float) Math.signum(scrollY) * 0.1f);
        return true;
    }

    @Override
    public void removed() {
        SprintHudClient.config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
