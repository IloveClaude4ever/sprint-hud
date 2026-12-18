package com.example.sprinthud.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class SprintHudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sprint-hud.json");

    // Position als Anteil des freien Platzes (0 = links/oben, 1 = rechts/unten).
    // So bleibt die Anzeige auch bei anderer Fenstergroesse an ihrem Platz.
    public double x = 0.01;
    public double y = 0.02;
    public float scale = 1.0f;
    /** Textfarbe als RGB, z. B. 0xFFFFFF fuer Weiss. */
    public int color = 0xFFFFFF;
    public boolean shadow = true;
    public boolean background = true;

    public static SprintHudConfig load() {
        if (Files.exists(FILE)) {
            try {
                SprintHudConfig loaded = GSON.fromJson(Files.readString(FILE), SprintHudConfig.class);
                if (loaded != null) return loaded;
            } catch (IOException | RuntimeException e) {
                System.err.println("[Sprint HUD] Einstellungen nicht lesbar: " + e.getMessage());
            }
        }
        return new SprintHudConfig();
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Sprint HUD] Einstellungen nicht gespeichert: " + e.getMessage());
        }
    }
}
