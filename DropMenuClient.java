package com.example.dropmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DropMenuClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen
                    || screen instanceof CreativeInventoryScreen
                    || screen instanceof GenericContainerScreen
                    || screen instanceof ShulkerBoxScreen) {
                Screens.getButtons(screen).add(ButtonWidget
                        .builder(Text.literal("Выбросить"),
                                button -> client.setScreen(new DropScreen(screen)))
                        .dimensions(width / 2 - 40, 2, 80, 16)
                        .build());
            }
        });
    }
}
