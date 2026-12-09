package com.example.sortkey.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Exposes SortKey's settings screen through Mod Menu's Configure button. */
public final class SortKeyModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SortConfigScreen::new;
    }
}
