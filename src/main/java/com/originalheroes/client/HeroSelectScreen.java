package com.originalheroes.client;

import com.originalheroes.Hero;
import com.originalheroes.Network;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public class HeroSelectScreen extends Screen {
    private final long opened = Util.getMillis();

    public HeroSelectScreen() { super(Component.translatable("screen.originalheroes.choose")); }

    @Override
    protected void init() {
        int column = width / 4;
        for (int i = 0; i < 4; i++) {
            Hero h = Hero.byIndex(i + 1);
            addRenderableWidget(Button.builder(Component.translatable("hero.originalheroes." + h.id), b -> {
                Network.send(0, h.ordinal());
                onClose();
            }).bounds(column * i + 5, height - 45, column - 10, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 15, 0xFFD54F);
        int column = width / 4;
        int size = Math.min(60, height / 4);
        for (int i = 0; i < 4; i++) {
            Hero h = Hero.byIndex(i + 1);
            int x = column * i + column / 2;
            // Entrance animation: heroes grow in one after another with a small bounce.
            float t = Math.max(0, Math.min(1, (Util.getMillis() - opened - i * 350) / 600F));
            float u = t - 1;
            float scale = 1 + 2.7F * u * u * u + 1.7F * u * u;
            if (t > 0 && minecraft != null && minecraft.player != null) {
                ClientData.preview = h;
                try {
                    InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, height - 85,
                            Math.max(1, (int) (size * scale)), x - mouseX, height / 2F - mouseY, minecraft.player);
                } finally {
                    ClientData.preview = null;
                }
                g.drawCenteredString(font, Component.translatable("hero.originalheroes." + h.id + ".desc"),
                        x, height - 65, 0xCCCCCC);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
