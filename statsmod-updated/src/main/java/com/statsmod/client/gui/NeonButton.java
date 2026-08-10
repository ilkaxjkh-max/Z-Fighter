package com.statsmod.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Blue-purple neon adventure-style button: gradient fill, glowing edge, brightens on hover. */
public class NeonButton extends ButtonWidget {

    private static final int TOP = 0xFF4B1FB8;
    private static final int BOTTOM = 0xFF1F6FB8;
    private static final int TOP_HOVER = 0xFF7A3CFF;
    private static final int BOTTOM_HOVER = 0xFF3CC7FF;
    private static final int EDGE = 0xFFD9B8FF;
    private static final int EDGE_HOVER = 0xFFFFFFFF;
    private static final int DISABLED = 0xFF2A2A38;

    /** Optional ARGB accent strip drawn across the top of the button (e.g. rarity color for a skill slot). */
    private Integer accentColor = null;
    /** Optional override for the button label's color; null falls back to the normal active/inactive color. */
    private Integer textColorOverride = null;
    /** Optional 1-5 slot number, drawn in the corner - lets a player see which bindable control fires this slot. */
    private Integer slotNumber = null;
    /** Optional icon texture (e.g. a skill's icon) - when set, this is drawn instead of the text label. */
    private Identifier icon = null;

    protected NeonButton(int x, int y, int w, int h, Text message, PressAction onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    public static NeonButton of(int x, int y, int w, int h, Text text, PressAction action) {
        return new NeonButton(x, y, w, h, text, action);
    }

    /** Sets or clears (pass null) the rarity-colored accent strip shown across the top of the button. */
    public void setAccent(Integer argbColor) {
        this.accentColor = argbColor;
    }

    /** Sets or clears (pass null) an override color for the button's text label. */
    public void setTextColor(Integer argbColor) {
        this.textColorOverride = argbColor;
    }

    /** Shows a small "1"-"5" style number in the bottom-right corner, marking which control activates this slot. */
    public void setSlotNumber(Integer number) {
        this.slotNumber = number;
    }

    /** Sets or clears (pass null) an icon texture drawn over the button body instead of the text label. */
    public void setIcon(Identifier icon) {
        this.icon = icon;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean hovered = this.isHovered();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();

        if (!this.active) {
            ctx.fill(x, y, x + w, y + h, DISABLED);
        } else {
            int top = hovered ? TOP_HOVER : TOP;
            int bottom = hovered ? BOTTOM_HOVER : BOTTOM;
            ctx.fillGradient(x, y, x + w, y + h, top, bottom);
        }

        if (accentColor != null) {
            ctx.fill(x + 2, y + 2, x + w - 2, y + 6, accentColor);
        }

        int edge = hovered ? EDGE_HOVER : EDGE;
        ctx.fill(x, y, x + w, y + 1, edge);
        ctx.fill(x, y + h - 1, x + w, y + h, edge);
        ctx.fill(x, y, x + 1, y + h, edge);
        ctx.fill(x + w - 1, y, x + w, y + h, edge);

        MinecraftClient mc = MinecraftClient.getInstance();

        if (icon != null) {
            // Icon replaces the text label - drawn just under the accent strip, inset from the edges.
            int iconTop = (accentColor != null) ? y + 7 : y + 3;
            int iconSize = Math.min(w - 6, (y + h - 3) - iconTop);
            int iconX = x + (w - iconSize) / 2;
            ctx.drawTexture(icon, iconX, iconTop, 0, 0, iconSize, iconSize, iconSize, iconSize);
        } else {
            int textColor = textColorOverride != null ? textColorOverride : (this.active ? 0xFFFFFFFF : 0xFF8A8A9A);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, this.getMessage(), x + w / 2, y + (h - 8) / 2, textColor);
        }

        if (slotNumber != null) {
            ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(slotNumber), x + w - 7, y + h - 9, 0xFFD9B8FF);
        }
    }
}
