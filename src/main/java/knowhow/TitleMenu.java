package knowhow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

class TitleMenu extends Screen {
    static boolean vanilla;

    TitleMenu() {
        super(Component.literal("Sonivo"));
    }

    @Override
    protected void init() {
        int y = height / 2 - 58;
        add("Singleplayer", () -> minecraft.gui.setScreen(new SelectWorldScreen(this)), y);
        add("Multiplayer", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)), y + 24);
        add("Sonivo", () -> minecraft.gui.setScreen(new KnowHow.Menu(this)), y + 48);
        add("Settings", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options)), y + 72);
        add("Quit", () -> minecraft.stop(), y + 96);
        addRenderableWidget(KnowHow.button("Vanilla menu", () -> {
            vanilla = true;
            minecraft.gui.setScreen(new TitleScreen());
        }, width - 98, height - 46, 90));
    }

    private void add(String text, Runnable run, int y) {
        addRenderableWidget(KnowHow.button(text, run, 24, y, 140));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xFF0E0E0E);
        g.fill(0, 24, width, 25, 0xFF2A2A2A);
        g.fill(0, height - 20, width, height, KnowHow.ACCENT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        g.text(font, "SONIVO", 24, 9, 0xFFF4F1EA);
        String who = minecraft.getUser().getName() + "  |  26.3";
        g.text(font, who, width - font.width(who) - 8, 9, 0xFFF4F1EA);

        if (width >= 360) {
            big(g, "SONI", 190, height / 2 - 55, 6, 0xFFF4F1EA);
            big(g, "VO", 190, height / 2 - 5, 6, KnowHow.ACCENT);
            g.text(font, "Play. Track. Beat yourself.", 192, height / 2 + 50, 0xFF9A968E);
        }

        String tick = "SONIVO * TRACK YOUR GAME * BEAT YOUR RECORDS * ";
        int w = font.width(tick);
        int shift = (int) (System.currentTimeMillis() / 40 % w);
        for (int x = -shift; x < width; x += w) {
            g.text(font, tick, x, height - 14, 0xFF0E0E0E, false);
        }
    }

    private void big(GuiGraphicsExtractor g, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
