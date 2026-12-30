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
        super(Component.literal("KnowHow"));
    }

    @Override
    protected void init() {
        int y = height / 2 - 55;
        add("Singleplayer", () -> minecraft.gui.setScreen(new SelectWorldScreen(this)), y);
        add("Multiplayer", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)), y + 24);
        add("KnowHow", () -> minecraft.gui.setScreen(new KnowHow.Menu(this)), y + 48);
        add("Settings", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options, false)), y + 72);
        add("Quit", () -> minecraft.stop(), y + 96);
        addRenderableWidget(KnowHow.button("Vanilla menu", () -> {
            vanilla = true;
            minecraft.gui.setScreen(new TitleScreen());
        }, width - 98, height - 28, 90));
    }

    private void add(String text, Runnable run, int y) {
        addRenderableWidget(KnowHow.button(text, run, 24, y, 140));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        g.text(font, "KNOWHOW", 24, height / 2 - 75, KnowHow.ACCENT);
        String who = minecraft.getUser().getName() + "  |  26.3";
        g.text(font, who, width - font.width(who) - 8, 8, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
