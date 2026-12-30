package knowhow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class FlatButton extends AbstractWidget {
    private final Runnable run;
    private float glow;

    static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 3, y, x + w - 3, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        g.fill(x, y + 3, x + w, y + h - 3, color);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    FlatButton(String text, Runnable run, int x, int y, int w) {
        super(x, y, w, 20, Component.literal(text));
        this.run = run;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        boolean hot = isHoveredOrFocused();
        int x = getX(), y = getY();
        glow += ((hot ? 1f : 0f) - glow) * 0.25f;
        round(g, x, y, width, height, hot ? KnowHow.ACCENT : 0xFF2A2A2A);
        round(g, x + 1, y + 1, width - 2, height - 2, hot ? KnowHow.ACCENT : 0xE6141414);
        var font = Minecraft.getInstance().font;
        g.text(font, getMessage().getString(), x + 8 + (int) (glow * 4), y + 6, hot ? 0xFF0E0E0E : 0xFFF4F1EA);
        if (hot) g.text(font, ">", x + width - 12, y + 6, 0xFF0E0E0E);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean twice) {
        run.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
