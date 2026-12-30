package knowhow;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

public class KnowHow implements ClientModInitializer {
    static int ACCENT = 0xFF22D3EE, PANEL = 0xB0101418;
    static final String[] NAMES = {"Keystrokes + CPS", "Info", "Armor", "Effects", "Reach + Combo", "Extras"};
    static final int[][] SIZE = {{82, 100}, {170, 52}, {60, 90}, {130, 60}, {90, 26}, {170, 130}};

    static class Config {
        boolean[] on = {true, true, true, true, true, true};
        int[][] pos = {{6, 36}, {100, 6}, {6, 145}, {100, 66}, {200, 6}, {100, 130}};
        int color, panel, profile = 1;
        int sessions, recordCombo;
        long recordMins, recordWalk;
        Extras.Profile other;
        java.util.Map<String, Extras.Point> marks = new java.util.HashMap<>(), deaths = new java.util.HashMap<>();
    }

    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("knowhow.json");
    static Config cfg = new Config();
    static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    static boolean wasLeft, wasRight;
    static Integer oldFov;
    static double reach;
    static int combo;
    static long lastHit;

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(FILE)) cfg = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (cfg.on.length != NAMES.length) cfg = new Config();
        } catch (Exception e) {
            System.out.println("[Sonivo] Could not read settings: " + e);
        }
        Extras.applyColors();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            cfg.sessions++;
            cfg.recordCombo = Math.max(cfg.recordCombo, Extras.bestCombo);
            cfg.recordMins = Math.max(cfg.recordMins, Extras.minutes());
            cfg.recordWalk = Math.max(cfg.recordWalk, Math.round(Extras.walked));
            save();
        });
        KeyMapping menu = key("menu", InputConstants.KEY_RSHIFT);
        KeyMapping zoom = key("zoom", InputConstants.KEY_C);

        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (level.isClientSide() && target instanceof net.minecraft.world.entity.LivingEntity) {
                long now = System.currentTimeMillis();
                combo = now - lastHit > 3000 ? 1 : combo + 1;
                lastHit = now;
                reach = Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
            }
            return net.minecraft.world.InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Extras.tick(mc);
            if (mc.player != null && mc.player.hurtTime > 0) combo = 0;
            if (mc.gui.screen() instanceof TitleScreen && !TitleMenu.vanilla) {
                mc.gui.setScreen(new TitleMenu());
            }
            while (menu.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new Menu(null));
            }
            var fov = mc.options.fov();
            if (zoom.isDown() && oldFov == null) {
                oldFov = fov.get();
                fov.set(30);
            } else if (!zoom.isDown() && oldFov != null) {
                fov.set(oldFov);
                oldFov = null;
            }
        });

        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TitleScreen && TitleMenu.vanilla) {
                net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(button("Sonivo menu", () -> {
                    TitleMenu.vanilla = false;
                    mc.gui.setScreen(new TitleMenu());
                }, 8, 8, 100));
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("knowhow", "hud"),
                (g, delta) -> drawHud(g));

    }

    static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.knowhow." + name, code, KeyMapping.Category.MISC));
    }

    static FlatButton button(String text, Runnable run, int x, int y, int w) {
        return new FlatButton(text, run, x, y, w);
    }

    static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(cfg));
        } catch (Exception e) {
            System.out.println("[Sonivo] Could not save settings: " + e);
        }
    }

    static int cps(ArrayDeque<Long> clicks, boolean down, boolean was) {
        long now = System.currentTimeMillis();
        if (down && !was) clicks.add(now);
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        return clicks.size();
    }

    static void box(GuiGraphicsExtractor g, String s, int x, int y, int w, boolean down) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + w, y + 22, down ? ACCENT : PANEL);
        g.text(font, s, x + (w - font.width(s)) / 2, y + 7, down ? 0xFF000000 : 0xFFFFFFFF);
    }

    static void line(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + font.width(s) + 6, y + 12, PANEL);
        g.text(font, s, x + 3, y + 2, color);
    }

    static void drawHud(GuiGraphicsExtractor g) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        var o = mc.options;
        boolean l = o.keyAttack.isDown(), r = o.keyUse.isDown();
        int lc = cps(left, l, wasLeft), rc = cps(right, r, wasRight);
        wasLeft = l;
        wasRight = r;

        if (cfg.on[0]) {
            int x = cfg.pos[0][0], y = cfg.pos[0][1];
            box(g, "W", x + 30, y, 22, o.keyUp.isDown());
            box(g, "A", x + 6, y + 24, 22, o.keyLeft.isDown());
            box(g, "S", x + 30, y + 24, 22, o.keyDown.isDown());
            box(g, "D", x + 54, y + 24, 22, o.keyRight.isDown());
            box(g, "L " + lc, x + 6, y + 48, 34, l);
            box(g, "R " + rc, x + 42, y + 48, 34, r);
            box(g, "SPACE", x + 6, y + 72, 70, o.keyJump.isDown());
        }
        if (cfg.on[1]) {
            int x = cfg.pos[1][0], y = cfg.pos[1][1];
            var net = mc.getConnection();
            var info = net == null ? null : net.getPlayerInfo(p.getUUID());
            var pos = p.blockPosition();
            var server = mc.getCurrentServer();
            line(g, mc.getFps() + " FPS | " + (info == null ? 0 : info.getLatency()) + " ms", x, y, ACCENT);
            line(g, "X " + pos.getX() + " Y " + pos.getY() + " Z " + pos.getZ(), x, y + 13, -1);
            line(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    + " | " + (server == null ? "Singleplayer" : server.ip), x, y + 26, -1);
            if (p.isSprinting()) line(g, "Sprinting", x, y + 39, ACCENT);
        }
        if (cfg.on[2]) {
            int x = cfg.pos[2][0], y = cfg.pos[2][1];
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                var item = p.getItemBySlot(slot);
                if (item.isEmpty()) continue;
                g.item(item, x, y);
                if (item.isDamageableItem()) {
                    int left = item.getMaxDamage() - item.getDamageValue();
                    int color = left * 5 < item.getMaxDamage() ? 0xFFFF5555 : -1;
                    line(g, String.valueOf(left), x + 19, y + 2, color);
                }
                y += 18;
            }
        }
        if (cfg.on[4]) {
            int x = cfg.pos[4][0], y = cfg.pos[4][1];
            if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
            line(g, String.format("Reach %.2f", reach), x, y, -1);
            line(g, "Combo " + combo, x, y + 13, ACCENT);
        }
        if (cfg.on[5]) Extras.draw(g, cfg.pos[5][0], cfg.pos[5][1]);
        if (cfg.on[3]) {
            int x = cfg.pos[3][0], y = cfg.pos[3][1];
            for (var e : p.getActiveEffects()) {
                int s = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "--" : String.format("%d:%02d", s / 60, s % 60);
                line(g, e.getEffect().value().getDisplayName().getString() + " "
                        + (e.getAmplifier() + 1) + "  " + time, x, y, -1);
                y += 13;
            }
        }
    }

    static class Menu extends Screen {
        private static final String[] TABS = {"HUD", "PvP", "Utility"};
        private static final int[] MODULE_TAB = {0, 0, 0, 0, 1, 0};
        private final Screen parent;
        private final List<FlatButton> items = new ArrayList<>();
        private final List<Integer> itemTabs = new ArrayList<>();
        private int tab;
        private String query = "";
        private final long opened = System.currentTimeMillis();

        Menu(Screen parent) {
            super(Component.literal("Sonivo"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            items.clear();
            itemTabs.clear();
            int x = width / 2 - 150, top = height / 2 - 100;
            for (int i = 0; i < TABS.length; i++) {
                int n = i;
                addRenderableWidget(button(TABS[i], () -> { tab = n; filter(); }, x + 8, top + 32 + i * 24, 70));
            }
            var search = new EditBox(font, x + 90, top + 8, 200, 18, Component.literal("Search"));
            search.setHint(Component.literal("Search..."));
            search.setValue(query);
            search.setResponder(t -> { query = t.toLowerCase(); filter(); });
            addRenderableWidget(search);
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                item(MODULE_TAB[i], NAMES[i] + ": " + (cfg.on[i] ? "ON" : "OFF"),
                        () -> { cfg.on[n] = !cfg.on[n]; save(); rebuildWidgets(); });
            }
            var sprint = minecraft.options.toggleSprint();
            item(1, "Toggle sprint: " + (sprint.get() ? "ON" : "OFF"),
                    () -> { sprint.set(!sprint.get()); minecraft.options.save(); rebuildWidgets(); });
            item(2, "Set waypoint here", () -> Extras.setWaypoint(minecraft));
            item(2, "Clear waypoint and death", () -> Extras.clearPoints(minecraft));
            item(2, "Change accent color", () -> { cfg.color = (cfg.color + 1) % 5; Extras.applyColors(); save(); });
            item(2, "Change HUD transparency", () -> { cfg.panel = (cfg.panel + 1) % 3; Extras.applyColors(); save(); });
            item(0, "HUD profile: " + cfg.profile, () -> { Extras.swapProfile(); rebuildWidgets(); });
            item(2, "Session recap", () -> minecraft.gui.setScreen(new Recap(this)));
            item(2, "Stopwatch start / stop", Extras::stopwatch);
            item(2, "Edit HUD", () -> minecraft.gui.setScreen(new Editor(this)));
            item(2, "Mod settings", this::openModMenu);
            addRenderableWidget(button("Done", this::onClose, x + 8, top + 204, 70));
            filter();
        }

        private void item(int itemTab, String text, Runnable run) {
            var b = button(text, run, width / 2 - 60, 0, 200);
            items.add(addRenderableWidget(b));
            itemTabs.add(itemTab);
        }

        private void filter() {
            int y = height / 2 - 68;
            for (int i = 0; i < items.size(); i++) {
                FlatButton b = items.get(i);
                b.visible = query.isEmpty() ? itemTabs.get(i) == tab
                        : b.getMessage().getString().toLowerCase().contains(query);
                if (b.visible) {
                    b.setY(y);
                    y += 22;
                }
            }
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
            super.extractBackground(g, mx, my, delta);
            int x = width / 2 - 150, y = height / 2 - 100;
            float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
            y += (int) ((1 - t) * (1 - t) * 24);
            FlatButton.round(g, x, y, 300, 232, ACCENT);
            FlatButton.round(g, x + 1, y + 1, 298, 230, 0xF00E0E0E);
            g.text(font, "SONIVO", x + 10, y + 13, ACCENT);
        }

        private void openModMenu() {
            try {
                Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                        .getMethod("createModsScreen", Screen.class).invoke(null, this);
                minecraft.gui.setScreen((Screen) screen);
            } catch (ReflectiveOperationException e) {
                System.out.println("[Sonivo] Mod Menu is not available: " + e);
            }
        }

        @Override
        public void onClose() {
            minecraft.gui.setScreen(parent);
        }
    }

    static class Editor extends Screen {
        private final Screen parent;
        private int held = -1;

        Editor(Screen parent) {
            super(Component.literal("Edit HUD"));
            this.parent = parent;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            super.extractRenderState(g, mx, my, delta);
            for (int i = 0; i < NAMES.length; i++) {
                int x = cfg.pos[i][0], y = cfg.pos[i][1];
                g.fill(x, y, x + SIZE[i][0], y + SIZE[i][1], PANEL);
                g.text(font, NAMES[i], x + 3, y + 3, ACCENT);
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
            for (int i = 0; i < NAMES.length; i++) {
                int x = cfg.pos[i][0], y = cfg.pos[i][1];
                if (e.x() >= x && e.x() < x + SIZE[i][0] && e.y() >= y && e.y() < y + SIZE[i][1]) {
                    held = i;
                    return true;
                }
            }
            return super.mouseClicked(e, twice);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
            if (held < 0) return false;
            // Centre the box on the cursor, snapped to a 4px grid
            cfg.pos[held][0] = Math.max(0, (int) e.x() - SIZE[held][0] / 2) / 4 * 4;
            cfg.pos[held][1] = Math.max(0, (int) e.y() - SIZE[held][1] / 2) / 4 * 4;
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent e) {
            held = -1;
            save();
            return true;
        }

        @Override
        public void onClose() {
            minecraft.gui.setScreen(parent);
        }
    }
}
