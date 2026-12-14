package com.example.sprinthud.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SprintHudClient implements ClientModInitializer {
    public static final String MOD_ID = "sprint-hud";
    public static SprintHudConfig config;

    @Override
    public void onInitializeClient() {
        config = SprintHudConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        KeyMapping editKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sprint-hud.edit", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (editKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new SprintHudEditScreen());
                }
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "sprint_status"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    // Im Bearbeiten-Menue zeichnet das Menue die Anzeige selbst
                    if (client.screen instanceof SprintHudEditScreen) return;
                    if (isSprintToggled(client)) {
                        SprintHudRenderer.draw(graphics);
                    }
                });
    }

    /** Wahr, wenn "Sprinten: Umschalten" eingestellt und Sprint gerade eingeschaltet ist. */
    private static boolean isSprintToggled(Minecraft client) {
        return client.player != null
                && client.options.toggleSprint().get()
                && client.options.keySprint.isDown();
    }
}
