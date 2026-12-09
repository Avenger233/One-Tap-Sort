package com.example.sortkey.neoforge;

import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod("sortkey")
public final class SortKeyNeoForge {
    public SortKeyNeoForge() {
        ModLoadingContext.get().registerExtensionPoint(IConfigScreenFactory.class,
                () -> (container, parent) -> new SortConfigScreen(parent));
    }
}
