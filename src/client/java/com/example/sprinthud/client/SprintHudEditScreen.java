package com.example.sprinthud.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Locale;

public class SprintHudEditScreen extends Screen {
    private static final float MIN_SCALE = 0.5f;
    private static final float MAX_SCALE = 5.0f;
    private static final float SCALE_STEP = 0.1f;

    private final Screen parent;
    private EditBox sizeBox;
    private EditBox xBox;
    private EditBox yBox;
    /** Wahr, solange wir die Textfelder selbst setzen, damit der Responder nicht zurueckschreibt. */
    private boolean updatingFields;
    private int layoutLeft;
    private int layoutTop;
    private boolean dragging;
    private double grabX;
    private double grabY;

    public SprintHudEditScreen() {
        this(null);
    }

    /** parent: the screen that "Done" returns to (for example Mod Menu). */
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
        layoutLeft = width / 2 - 75;
        layoutTop = height / 2 - 70;
        int left = layoutLeft;
        int top = layoutTop;

        // Zeile 1: Groesse mit Zahl
        addRenderableWidget(Button.builder(Component.literal("-"), b -> changeScale(-SCALE_STEP))
                .bounds(left, top, 20, 20).build());
        sizeBox = new EditBox(font, left + 24, top, 102, 20, Component.translatable("screen.sprint-hud.size"));
        sizeBox.setFilter(s -> s.matches("\\d{0,2}([.,]\\d{0,2})?"));
        sizeBox.setResponder(text -> {
            if (updatingFields) return;
            Float value = parseNumber(text);
            if (value != null) {
                config.scale = Mth.clamp(value, MIN_SCALE, MAX_SCALE);
                refreshFields(false, true, true);
            }
        });
        addRenderableWidget(sizeBox);
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeScale(SCALE_STEP))
                .bounds(left + 130, top, 20, 20).build());

        // Zeile 2: X und Y in GUI-Pixeln
        xBox = new EditBox(font, left + 12, top + 24, 58, 20, Component.literal("X"));
        xBox.setFilter(s -> s.matches("\\d{0,5}"));
        xBox.setResponder(text -> {
            if (updatingFields || text.isEmpty()) return;
            double free = width - SprintHudRenderer.width();
            if (free > 0) config.x = Mth.clamp(Integer.parseInt(text) / free, 0.0, 1.0);
        });
        addRenderableWidget(xBox);
        yBox = new EditBox(font, left + 92, top + 24, 58, 20, Component.literal("Y"));
        yBox.setFilter(s -> s.matches("\\d{0,5}"));
        yBox.setResponder(text -> {
            if (updatingFields || text.isEmpty()) return;
            double free = height - SprintHudRenderer.height();
            if (free > 0) config.y = Mth.clamp(Integer.parseInt(text) / free, 0.0, 1.0);
        });
        addRenderableWidget(yBox);

        // Zeilen 3 bis 5: Optionen
        addRenderableWidget(Button.builder(colorLabel(), b -> {
            config.colorIndex = (config.colorIndex + 1) % SprintHudRenderer.COLOR_COUNT;
            b.setMessage(colorLabel());
        }).bounds(left, top + 48, 150, 20).build());
        addRenderableWidget(Button.builder(onOff("screen.sprint-hud.background", config.background), b -> {
            config.background = !config.background;
            b.setMessage(onOff("screen.sprint-hud.background", config.background));
        }).bounds(left, top + 72, 150, 20).build());
        addRenderableWidget(Button.builder(onOff("screen.sprint-hud.shadow", config.shadow), b -> {
            config.shadow = !config.shadow;
            b.setMessage(onOff("screen.sprint-hud.shadow", config.shadow));
        }).bounds(left, top + 96, 150, 20).build());

        // Zeile 6: Zuruecksetzen und Fertig
        addRenderableWidget(Button.builder(Component.translatable("screen.sprint-hud.reset"), b -> {
            SprintHudClient.config = new SprintHudConfig();
            rebuildWidgets();
        }).bounds(left, top + 120, 73, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.sprint-hud.done"), b -> onClose())
                .bounds(left + 77, top + 120, 73, 20).build());

        refreshFields(true, true, true);
    }

    private static Float parseNumber(String text) {
        try {
            return Float.parseFloat(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatScale(float scale) {
        return String.format(Locale.US, "%.1f", scale);
    }

    private static Component colorLabel() {
        int index = Math.floorMod(SprintHudClient.config.colorIndex, SprintHudRenderer.COLOR_COUNT);
        return Component.translatable("screen.sprint-hud.color",
                Component.translatable("screen.sprint-hud.color." + index));
    }

    private static Component onOff(String key, boolean on) {
        return Component.translatable(key, Component.translatable(on ? "options.on" : "options.off"));
    }

    private void changeScale(float step) {
        SprintHudConfig config = SprintHudClient.config;
        float next = Math.round((config.scale + step) * 10f) / 10f;
        config.scale = Mth.clamp(next, MIN_SCALE, MAX_SCALE);
        refreshFields(true, true, true);
    }

    /** Schreibt die aktuellen Werte in die Textfelder. */
    private void refreshFields(boolean size, boolean x, boolean y) {
        if (sizeBox == null) return;
        updatingFields = true;
        try {
            if (size) sizeBox.setValue(formatScale(SprintHudClient.config.scale));
            if (x) xBox.setValue(Integer.toString(Math.round(SprintHudRenderer.left(width))));
            if (y) yBox.setValue(Integer.toString(Math.round(SprintHudRenderer.top(height))));
        } finally {
            updatingFields = false;
        }
    }

    /** Only dim the background slightly so the game stays visible. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, Component.translatable("screen.sprint-hud.hint"),
                width / 2, layoutTop - 14, 0xFFFFFFFF);
        graphics.drawString(font, "X", layoutLeft + 2, layoutTop + 30, 0xFFFFFFFF);
        graphics.drawString(font, "Y", layoutLeft + 82, layoutTop + 30, 0xFFFFFFFF);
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
        refreshFields(false, true, true);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        changeScale((float) Math.signum(scrollY) * SCALE_STEP);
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
