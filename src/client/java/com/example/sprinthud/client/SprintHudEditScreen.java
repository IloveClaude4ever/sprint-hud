package com.example.sprinthud.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Locale;

public class SprintHudEditScreen extends Screen {
    private static final float MIN_SCALE = 0.5f;
    private static final float MAX_SCALE = 3.0f;
    private static final float SCALE_STEP = 0.05f;

    // Aufbau des Panels (alle Werte in GUI-Pixeln)
    private static final int PADDING = 10;
    private static final int COLUMN_WIDTH = 150;
    private static final int COLUMN_GAP = 12;
    private static final int SV_W = 80;
    private static final int SV_H = 80;
    private static final int HUE_H = 10;
    private static final int PANEL_W = PADDING * 2 + COLUMN_WIDTH + COLUMN_GAP + SV_W;
    private static final int PANEL_H = 204;
    private static final int TITLE_H = 24;

    // Farben des Panels
    private static final int COLOR_BORDER = 0xFF3A3F4B;
    private static final int COLOR_PANEL = 0xF0171A20;
    private static final int COLOR_TITLE_BAR = 0xFF20242B;
    private static final int COLOR_DIVIDER = 0xFF2E323B;
    private static final int COLOR_SECTION = 0xFF8F96A3;
    private static final int COLOR_TEXT = 0xFFFFFFFF;

    private final Screen parent;
    private SizeSlider sizeSlider;
    private EditBox xBox;
    private EditBox yBox;
    private EditBox hexBox;
    /** Wahr, solange wir die Textfelder selbst setzen, damit der Responder nicht zurueckschreibt. */
    private boolean updatingFields;

    private int panelLeft;
    private int panelTop;
    private int contentLeft;
    private int contentTop;
    private int pickerLeft;
    private int svTop;
    private int hueTop;

    // Farbwaehler: Farbton, Saettigung, Helligkeit (jeweils 0 bis 1)
    private float hue;
    private float sat;
    private float val;
    private boolean draggingSv;
    private boolean draggingHue;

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
        panelLeft = Math.max(2, (width - PANEL_W) / 2);
        panelTop = Math.max(2, (height - PANEL_H) / 2 - 6);
        contentLeft = panelLeft + PADDING;
        contentTop = panelTop + TITLE_H + 6;
        pickerLeft = contentLeft + COLUMN_WIDTH + COLUMN_GAP;
        svTop = contentTop + 10;
        hueTop = svTop + SV_H + 6;

        setFromRgb(config.color);
        config.scale = Mth.clamp(config.scale, MIN_SCALE, MAX_SCALE);

        // Linke Spalte, Abschnitt "Size"
        sizeSlider = new SizeSlider(contentLeft, contentTop + 10, COLUMN_WIDTH, 20);
        addRenderableWidget(sizeSlider);

        // Abschnitt "Position": X und Y in GUI-Pixeln
        int posY = contentTop + 44;
        xBox = new EditBox(font, contentLeft + 12, posY, 58, 20, Component.literal("X"));
        xBox.setFilter(s -> s.matches("\\d{0,5}"));
        xBox.setResponder(text -> {
            if (updatingFields || text.isEmpty()) return;
            double free = width - SprintHudRenderer.width();
            if (free > 0) config.x = Mth.clamp(Integer.parseInt(text) / free, 0.0, 1.0);
        });
        addRenderableWidget(xBox);
        yBox = new EditBox(font, contentLeft + 92, posY, 58, 20, Component.literal("Y"));
        yBox.setFilter(s -> s.matches("\\d{0,5}"));
        yBox.setResponder(text -> {
            if (updatingFields || text.isEmpty()) return;
            double free = height - SprintHudRenderer.height();
            if (free > 0) config.y = Mth.clamp(Integer.parseInt(text) / free, 0.0, 1.0);
        });
        addRenderableWidget(yBox);

        // Abschnitt "Style"
        addRenderableWidget(Button.builder(onOff("screen.sprint-hud.background", config.background), b -> {
            config.background = !config.background;
            b.setMessage(onOff("screen.sprint-hud.background", config.background));
        }).bounds(contentLeft, contentTop + 78, COLUMN_WIDTH, 20).build());
        addRenderableWidget(Button.builder(onOff("screen.sprint-hud.shadow", config.shadow), b -> {
            config.shadow = !config.shadow;
            b.setMessage(onOff("screen.sprint-hud.shadow", config.shadow));
        }).bounds(contentLeft, contentTop + 102, COLUMN_WIDTH, 20).build());

        // Rechte Spalte, Abschnitt "Color": Hex-Feld unter Quadrat und Farbtonleiste
        hexBox = new EditBox(font, pickerLeft, hueTop + HUE_H + 6, SV_W, 20,
                Component.translatable("screen.sprint-hud.hex"));
        hexBox.setFilter(s -> s.matches("#?[0-9a-fA-F]{0,6}"));
        hexBox.setResponder(text -> {
            if (updatingFields) return;
            String digits = text.startsWith("#") ? text.substring(1) : text;
            if (digits.length() == 6) {
                config.color = Integer.parseInt(digits, 16);
                setFromRgb(config.color);
            }
        });
        addRenderableWidget(hexBox);

        // Fusszeile: Zuruecksetzen und Fertig
        int footerY = contentTop + 146;
        int footerW = (PANEL_W - 2 * PADDING - 4) / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.sprint-hud.reset"), b -> {
            SprintHudClient.config = new SprintHudConfig();
            rebuildWidgets();
        }).bounds(contentLeft, footerY, footerW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.sprint-hud.done"), b -> onClose())
                .bounds(contentLeft + footerW + 4, footerY, footerW, 20).build());

        refreshFields(true, true);
        refreshHex();
    }

    private static Component onOff(String key, boolean on) {
        return Component.translatable(key, Component.translatable(on ? "options.on" : "options.off"));
    }

    private void changeScale(float step) {
        SprintHudConfig config = SprintHudClient.config;
        float next = Math.round((config.scale + step) * 20f) / 20f;
        config.scale = Mth.clamp(next, MIN_SCALE, MAX_SCALE);
        if (sizeSlider != null) sizeSlider.sync();
        refreshFields(true, true);
    }

    /** Schreibt die aktuelle Position in die X- und Y-Felder. */
    private void refreshFields(boolean x, boolean y) {
        if (xBox == null) return;
        updatingFields = true;
        try {
            if (x) xBox.setValue(Integer.toString(Math.round(SprintHudRenderer.left(width))));
            if (y) yBox.setValue(Integer.toString(Math.round(SprintHudRenderer.top(height))));
        } finally {
            updatingFields = false;
        }
    }

    private void refreshHex() {
        if (hexBox == null) return;
        updatingFields = true;
        try {
            hexBox.setValue(String.format(Locale.US, "#%06X", SprintHudClient.config.color & 0xFFFFFF));
        } finally {
            updatingFields = false;
        }
    }

    // ---- Farbumrechnung (selbst geschrieben, damit keine Minecraft-Hilfsmethode noetig ist) ----

    private static int hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1f - s);
        float q = v * (1f - s * f);
        float t = v * (1f - s * (1f - f));
        float r = 0f;
        float g = 0f;
        float b = 0f;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
    }

    private void setFromRgb(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        val = max;
        sat = max == 0f ? 0f : d / max;
        if (d > 0f) { // bei Grau bleibt der alte Farbton erhalten
            float h;
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
            if (h < 0f) h += 1f;
            hue = h;
        }
    }

    private void applyPicker() {
        SprintHudClient.config.color = hsvToRgb(hue, sat, val);
        refreshHex();
    }

    private boolean inSv(double x, double y) {
        return x >= pickerLeft && x < pickerLeft + SV_W && y >= svTop && y < svTop + SV_H;
    }

    private boolean inHue(double x, double y) {
        return x >= pickerLeft && x < pickerLeft + SV_W && y >= hueTop && y < hueTop + HUE_H;
    }

    private void updateSv(double x, double y) {
        sat = (float) Mth.clamp((x - pickerLeft) / (SV_W - 1), 0.0, 1.0);
        val = 1f - (float) Mth.clamp((y - svTop) / (SV_H - 1), 0.0, 1.0);
        applyPicker();
    }

    private void updateHue(double x) {
        hue = (float) Mth.clamp((x - pickerLeft) / SV_W, 0.0, 0.999);
        applyPicker();
    }

    // ---- Zeichnen ----

    private void drawPicker(GuiGraphics graphics) {
        // Quadrat: links nach rechts mehr Saettigung, oben nach unten dunkler
        graphics.fill(pickerLeft - 1, svTop - 1, pickerLeft + SV_W + 1, svTop + SV_H + 1, COLOR_BORDER);
        for (int i = 0; i < SV_W; i++) {
            float s = i / (float) (SV_W - 1);
            graphics.fillGradient(pickerLeft + i, svTop, pickerLeft + i + 1, svTop + SV_H,
                    0xFF000000 | hsvToRgb(hue, s, 1f), 0xFF000000);
        }
        // Farbtonleiste
        graphics.fill(pickerLeft - 1, hueTop - 1, pickerLeft + SV_W + 1, hueTop + HUE_H + 1, COLOR_BORDER);
        for (int i = 0; i < SV_W; i++) {
            graphics.fill(pickerLeft + i, hueTop, pickerLeft + i + 1, hueTop + HUE_H,
                    0xFF000000 | hsvToRgb(i / (float) SV_W, 1f, 1f));
        }
        // Markierungen
        int mx = pickerLeft + Math.round(sat * (SV_W - 1));
        int my = svTop + Math.round((1f - val) * (SV_H - 1));
        graphics.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
        graphics.fill(mx - 1, my - 1, mx + 2, my + 2, 0xFF000000 | (SprintHudClient.config.color & 0xFFFFFF));
        int hx = pickerLeft + Math.round(hue * SV_W);
        graphics.fill(hx - 1, hueTop - 2, hx + 1, hueTop + HUE_H + 2, 0xFFFFFFFF);
    }

    private void drawSection(GuiGraphics graphics, String key, int x, int y) {
        graphics.drawString(font, Component.translatable(key), x, y, COLOR_SECTION, false);
    }

    /** Zeichnet Abdunkelung, Panel, Titelleiste und feste Beschriftungen unter den Bedienelementen. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x40000000);

        // Panel mit Rand und Titelleiste
        graphics.fill(panelLeft - 1, panelTop - 1, panelLeft + PANEL_W + 1, panelTop + PANEL_H + 1, COLOR_BORDER);
        graphics.fill(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + PANEL_H, COLOR_PANEL);
        graphics.fill(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + TITLE_H, COLOR_TITLE_BAR);
        graphics.fill(panelLeft, panelTop + TITLE_H, panelLeft + PANEL_W, panelTop + TITLE_H + 1, COLOR_DIVIDER);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sprint-hud.title").withStyle(ChatFormatting.BOLD),
                panelLeft + PANEL_W / 2, panelTop + (TITLE_H - font.lineHeight) / 2, COLOR_TEXT);

        // Abschnittsueberschriften
        drawSection(graphics, "screen.sprint-hud.section.size", contentLeft, contentTop);
        drawSection(graphics, "screen.sprint-hud.section.position", contentLeft, contentTop + 34);
        drawSection(graphics, "screen.sprint-hud.section.style", contentLeft, contentTop + 68);
        drawSection(graphics, "screen.sprint-hud.section.color", pickerLeft, contentTop);

        // Beschriftung der X/Y-Felder und Trennlinie ueber der Fusszeile
        graphics.drawString(font, "X", contentLeft + 2, contentTop + 50, COLOR_TEXT, false);
        graphics.drawString(font, "Y", contentLeft + 82, contentTop + 50, COLOR_TEXT, false);
        graphics.fill(panelLeft + PADDING, contentTop + 138, panelLeft + PANEL_W - PADDING,
                contentTop + 139, COLOR_DIVIDER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        drawPicker(graphics);
        graphics.drawCenteredString(font, Component.translatable("screen.sprint-hud.hint"),
                width / 2, panelTop + PANEL_H + 6, 0xFFAAAAAA);
        SprintHudRenderer.draw(graphics);
    }

    // ---- Maus ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() != 0) return false;
        if (inSv(event.x(), event.y())) {
            draggingSv = true;
            updateSv(event.x(), event.y());
            return true;
        }
        if (inHue(event.x(), event.y())) {
            draggingHue = true;
            updateHue(event.x());
            return true;
        }
        float left = SprintHudRenderer.left(width);
        float top = SprintHudRenderer.top(height);
        if (event.x() >= left && event.x() <= left + SprintHudRenderer.width()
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
        if (draggingSv) {
            updateSv(event.x(), event.y());
            return true;
        }
        if (draggingHue) {
            updateHue(event.x());
            return true;
        }
        if (!dragging) return super.mouseDragged(event, dragX, dragY);
        double freeX = width - SprintHudRenderer.width();
        double freeY = height - SprintHudRenderer.height();
        if (freeX > 0) SprintHudClient.config.x = Mth.clamp((event.x() - grabX) / freeX, 0.0, 1.0);
        if (freeY > 0) SprintHudClient.config.y = Mth.clamp((event.y() - grabY) / freeY, 0.0, 1.0);
        refreshFields(true, true);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        draggingSv = false;
        draggingHue = false;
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

    /** Regler fuer die Groesse, zeigt den Wert in Prozent (50 % bis 300 %). */
    private class SizeSlider extends AbstractSliderButton {
        SizeSlider(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty(), toSlider(SprintHudClient.config.scale));
            updateMessage();
        }

        private static double toSlider(float scale) {
            return (scale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.sprint-hud.size",
                    Math.round(SprintHudClient.config.scale * 100f)));
        }

        @Override
        protected void applyValue() {
            float raw = MIN_SCALE + (float) value * (MAX_SCALE - MIN_SCALE);
            SprintHudClient.config.scale = Mth.clamp(Math.round(raw * 20f) / 20f, MIN_SCALE, MAX_SCALE);
            refreshFields(true, true);
        }

        /** Stellt den Regler auf den aktuellen Wert, wenn er von aussen geaendert wurde. */
        void sync() {
            value = toSlider(SprintHudClient.config.scale);
            updateMessage();
        }
    }
}
