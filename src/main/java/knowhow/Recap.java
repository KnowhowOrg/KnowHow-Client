package knowhow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A summary card for this play session. */
class Recap extends Screen {
    private final Screen parent;

    Recap(Screen parent) {
        super(Component.literal("Session recap"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(KnowHow.button("Back", this::onClose, width / 2 + 2, height / 2 + 75, 98));
        addRenderableWidget(KnowHow.button("Copy card", () -> minecraft.keyboardHandler.setClipboard(card()),
                width / 2 - 100, height / 2 + 75, 98));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = width / 2 - 100, y = height / 2 - 70;
        FlatButton.round(g, x, y, 200, 135, 0xF00E0E0E);
        String[] rows = rows();
        for (int i = 0; i < rows.length; i++) {
            g.text(font, rows[i], x + 14, y + 12 + i * 20, i == 0 ? KnowHow.ACCENT : 0xFFF4F1EA);
        }
        super.extractRenderState(g, mx, my, delta);
    }

    private String[] rows() {
        var c = KnowHow.cfg;
        return new String[]{"YOUR SONIVO SESSION",
                "Played: " + Extras.minutes() + " min (best " + Math.max(c.recordMins, Extras.minutes()) + ")",
                "Walked: " + Math.round(Extras.walked) + " m (best " + Math.max(c.recordWalk, Math.round(Extras.walked)) + ")",
                "Best combo: " + Extras.bestCombo + " (best " + Math.max(c.recordCombo, Extras.bestCombo) + ")",
                "Deaths: " + Extras.deaths,
                "Sessions finished: " + c.sessions};
    }

    private String card() {
        return String.join("\n", rows());
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
