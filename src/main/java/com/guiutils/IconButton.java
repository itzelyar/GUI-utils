package com.guiutils;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A small button with a picture made of pixels. */
class IconButton extends AbstractWidget {
    private final Consumer<MouseButtonEvent> press;
    private String[] art;

    IconButton(int width, int height, String[] art, Component name, Component tooltip, Consumer<MouseButtonEvent> press) {
        super(0, 0, width, height, name);
        this.art = art;
        this.press = press;
        this.setTooltip(Tooltip.create(tooltip));
    }

    void show(String[] art, Component tooltip) {
        this.art = art;
        this.setTooltip(Tooltip.create(tooltip));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int x = this.getX(), y = this.getY(), r = x + this.getWidth(), b = y + this.getHeight();
        boolean over = this.isHovered();
        g.fill(x, y, r, b, over ? 0xFFFFFFFF : 0xFF373737);
        g.fill(x + 1, y + 1, r - 1, b - 1, over ? 0xFF6F7FB8 : 0xFF6E6E6E);
        g.fill(x + 1, y + 1, r - 2, b - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, r - 2, b - 2, over ? 0xFFCDD8FF : 0xFFC6C6C6);
        paint(g, this.art, x + (this.getWidth() - this.art[0].length()) / 2, y + (this.getHeight() - this.art.length) / 2);
    }

    /** Every letter is one pixel. */
    static void paint(GuiGraphicsExtractor g, String[] art, int x, int y) {
        for (int j = 0; j < art.length; j++) {
            String line = art[j];
            for (int i = 0; i < line.length(); ) {
                char c = line.charAt(i);
                int end = i + 1;
                while (end < line.length() && line.charAt(end) == c) end++;
                int color = switch (c) {
                    case '#' -> 0xFF2F2F2F;
                    case 'w' -> 0xFFFFFFFF;
                    case 'g' -> 0xFF3E9B35;
                    case 'l' -> 0xFF7FD957;
                    case 'r' -> 0xFFC8372D;
                    case 'y' -> 0xFFF2B632;
                    case 'o' -> 0xFF8A5A2B;
                    case 'b' -> 0xFF3B6FD1;
                    case 'd' -> 0xFF7A7A7A;
                    default -> 0;
                };
                if (color != 0) g.fill(x + i, y + j, x + end, y + j + 1, color);
                i = end;
            }
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) { this.press.accept(event); }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) { this.defaultButtonNarrationText(output); }
}
