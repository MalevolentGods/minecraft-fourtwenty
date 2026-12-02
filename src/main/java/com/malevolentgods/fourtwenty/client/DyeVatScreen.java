package com.malevolentgods.fourtwenty.client;

import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.malevolentgods.fourtwenty.tiedye.DyeVatMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * The Dye Vat's window: eight pattern buttons over the plain piece, four vial slots and the result. Drawn in flat panels, no texture.
 */
public class DyeVatScreen extends AbstractContainerScreen<DyeVatMenu> {
    private static final int PANEL = 0xFFC6C6C6, EDGE = 0xFF555555, LIGHT = 0xFFFFFFFF, SLOT = 0xFF8B8B8B;
    private final List<Button> patterns = new ArrayList<>();

    public DyeVatScreen(DyeVatMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 200;
        inventoryLabelY = imageHeight - 94;
    }

    @Override protected void init() {
        super.init();
        patterns.clear();
        for (int p = 0; p < TieDyeRules.PATTERNS.size(); p++) {
            final int id = p;
            Button b = Button.builder(Component.translatable("tiedye.fourtwenty.pattern." + p), btn -> {
                if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }).bounds(leftPos + 8 + (p % 4) * 40, topPos + 16 + (p / 4) * 18, 39, 16).build();
            patterns.add(addRenderableWidget(b));
        }
    }

    @Override protected void containerTick() {
        super.containerTick();
        for (int p = 0; p < patterns.size(); p++) patterns.get(p).active = p != menu.pattern();
    }

    @Override protected void renderBg(@Nonnull GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, EDGE);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PANEL);
        for (var slot : menu.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, LIGHT);
            g.fill(sx, sy, sx + 17, sy + 17, EDGE);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT);
        }
        // an arrow from the vials to the result
        g.fill(x + 136, y + 69, x + 144, y + 71, EDGE);
        g.drawString(font, Component.translatable("tiedye.fourtwenty.vat.piece"), x + 8, y + 52, 0xFF404040, false);
        g.drawString(font, Component.translatable("tiedye.fourtwenty.vat.vials"), x + 62, y + 52, 0xFF404040, false);
    }

    @Override public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
