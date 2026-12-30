package knowhow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

class Extras {
    static final int[] COLORS = {0xFF22D3EE, 0xFFFBBF24, 0xFF34D399, 0xFFF472B6, 0xFFA78BFA};
    static final int[] PANELS = {0xB0101418, 0x60101418, 0xE0101418};
    static final long START = System.currentTimeMillis();
    private static boolean wasDead;
    static int deaths, bestCombo;
    static double walked, speed;
    private static net.minecraft.world.phys.Vec3 last;
    private static long watchStart, watchTotal;

    static long minutes() {
        return (System.currentTimeMillis() - START) / 60000;
    }

    static void stopwatch() {
        if (watchStart == 0) {
            watchTotal = 0;
            watchStart = System.currentTimeMillis();
        } else {
            watchTotal = System.currentTimeMillis() - watchStart;
            watchStart = 0;
        }
    }

    static class Point {
        int x, y, z;
        Point(BlockPos p) { x = p.getX(); y = p.getY(); z = p.getZ(); }
    }

    static class Profile {
        boolean[] on;
        int[][] pos;
    }

    static void applyColors() {
        KnowHow.ACCENT = COLORS[KnowHow.cfg.color % COLORS.length];
        KnowHow.PANEL = PANELS[KnowHow.cfg.panel % PANELS.length];
    }

    /** Identifies the world or server plus the dimension, so waypoints don't mix. */
    static String place(Minecraft mc) {
        var server = mc.getCurrentServer();
        var local = mc.getSingleplayerServer();
        String world = server != null ? server.ip
                : local != null ? local.getWorldData().getLevelName() : "other";
        return world + "|" + mc.player.level().dimension();
    }

    static void tick(Minecraft mc) {
        if (mc.player == null) return;
        boolean dead = mc.player.isDeadOrDying();
        var here = mc.player.position();
        double step = last == null ? 0 : Math.hypot(here.x - last.x, here.z - last.z);
        last = here;
        if (step > 10) step = 0; // teleport or world change
        walked += step;
        speed = step * 20;
        bestCombo = Math.max(bestCombo, KnowHow.combo);
        if (dead && !wasDead) deaths++;
        if (dead && !wasDead) {
            KnowHow.cfg.deaths.put(place(mc), new Point(mc.player.blockPosition()));
            KnowHow.save();
        }
        wasDead = dead;
    }

    static void setWaypoint(Minecraft mc) {
        if (mc.player == null) return;
        KnowHow.cfg.marks.put(place(mc), new Point(mc.player.blockPosition()));
        KnowHow.save();
    }

    static void clearPoints(Minecraft mc) {
        if (mc.player == null) return;
        KnowHow.cfg.marks.remove(place(mc));
        KnowHow.cfg.deaths.remove(place(mc));
        KnowHow.save();
    }

    static void swapProfile() {
        var c = KnowHow.cfg;
        Profile now = new Profile();
        now.on = c.on.clone();
        now.pos = copy(c.pos);
        if (c.other != null && c.other.on.length == c.on.length) {
            c.on = c.other.on;
            c.pos = c.other.pos;
        }
        c.other = now;
        c.profile = 3 - c.profile;
        KnowHow.save();
    }

    private static int[][] copy(int[][] a) {
        int[][] out = new int[a.length][];
        for (int i = 0; i < a.length; i++) out[i] = a[i].clone();
        return out;
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        int yaw = Math.floorMod(Math.round(p.getYRot() / 45f), 8);
        String biome = p.level().getBiome(p.blockPosition()).unwrapKey()
                .map(k -> k.identifier().getPath().replace('_', ' ')).orElse("unknown");
        KnowHow.line(g, dirs[yaw] + " | " + biome, x, y, KnowHow.ACCENT);
        long secs = (System.currentTimeMillis() - START) / 1000;
        KnowHow.line(g, "Day " + p.level().getGameTime() / 24000 + " | Session "
                + secs / 3600 + "h " + secs / 60 % 60 + "m", x, y += 13, -1);

        int totems = 0, arrows = 0, food = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var s = inv.getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
            if (s.is(ItemTags.ARROWS)) arrows += s.getCount();
            if (s.has(DataComponents.FOOD)) food += s.getCount();
        }
        KnowHow.line(g, "Totems " + totems + "  Arrows " + arrows + "  Food " + food, x, y += 13, -1);

        var rt = Runtime.getRuntime();
        KnowHow.line(g, String.format("%.1f m/s | RAM %d MB", speed,
                (rt.totalMemory() - rt.freeMemory()) / 1048576), x, y += 13, -1);
        if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && !p.level().getBlockState(hit.getBlockPos()).isAir()) {
            KnowHow.line(g, p.level().getBlockState(hit.getBlockPos()).getBlock().getName().getString(),
                    x, y += 13, KnowHow.ACCENT);
        }
        long ms = watchStart == 0 ? watchTotal : System.currentTimeMillis() - watchStart;
        if (ms > 0) KnowHow.line(g, String.format("Timer %d:%04.1f", ms / 60000, ms % 60000 / 1000.0), x, y += 13, -1);

        var c = KnowHow.cfg;
        if (c.recordCombo > 0 && bestCombo > c.recordCombo) {
            KnowHow.line(g, "NEW COMBO RECORD: " + bestCombo, x, y += 13, KnowHow.ACCENT);
        }
        if (c.recordWalk > 0 && walked > c.recordWalk) {
            KnowHow.line(g, "NEW DISTANCE RECORD", x, y += 13, KnowHow.ACCENT);
        }

        String place = place(mc);
        y = point(g, "Waypoint", KnowHow.cfg.marks.get(place), x, y);
        y = point(g, "Death", KnowHow.cfg.deaths.get(place), x, y);

        if (p.getHealth() <= 6) KnowHow.line(g, "LOW HEALTH", x, y += 13, 0xFFFF5555);
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var item = p.getItemBySlot(slot);
            if (item.isDamageableItem()
                    && (item.getMaxDamage() - item.getDamageValue()) * 10 < item.getMaxDamage()) {
                KnowHow.line(g, "ARMOR ABOUT TO BREAK", x, y += 13, 0xFFFF5555);
                break;
            }
        }
    }

    private static int point(GuiGraphicsExtractor g, String name, Point w, int x, int y) {
        if (w == null) return y;
        var pos = Minecraft.getInstance().player.blockPosition();
        long dist = Math.round(Math.hypot(w.x - pos.getX(), w.z - pos.getZ()));
        KnowHow.line(g, name + " " + w.x + " " + w.y + " " + w.z + " (" + dist + "m)", x, y += 13, -1);
        return y;
    }
}
