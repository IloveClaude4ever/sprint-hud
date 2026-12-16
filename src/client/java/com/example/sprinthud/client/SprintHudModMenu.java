package com.example.sprinthud.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Zeigt in Mod Menu bei "Sprint HUD" den Einstellungs-Button. */
public class SprintHudModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SprintHudEditScreen::new;
    }
}
