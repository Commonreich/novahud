package dev.novahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.item.ItemStack;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Hud {
    static final int[] THEMES = {0xFF8B5CF6, 0xFF06B6D4, 0xFF22C55E, 0xFFF43F5E, 0xFFF59E0B};

    static final int[] BACKGROUNDS = {0x14141F, 0x000000, 0xF3F4F6, 0xEA580C, 0x1D4ED8, 0xB91C1C, 0x15803D, 0x6D28D9};
    static final String[] BACKGROUND_NAMES = {"Ciemny", "Czarny", "Biały", "Pomarańczowy", "Niebieski", "Czerwony", "Zielony", "Fioletowy"};

    static int backgroundIndex() {
        return Math.floorMod(Config.INSTANCE.background, BACKGROUNDS.length);
    }

    static int background() { return BACKGROUNDS[backgroundIndex()]; }

    static boolean light() { return backgroundIndex() == 2; }

    static int text() { return light() ? 0xFF111827 : 0xFFF9FAFB; }

    static int accent() {
        // na kolorowych tłach żółty akcent, żeby był widoczny
        if (backgroundIndex() > 2) return 0xFFFDE047;
        return THEMES[Math.floorMod(Config.INSTANCE.theme, THEMES.length)];
    }

    /** Kolor kart i przycisków: tło lekko rozjaśnione (na białym przyciemnione). */
    static int surface(float amount) {
        int bg = background(), to = light() ? 0 : 255, out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ch = (bg >> shift) & 255;
            out |= Math.round(ch + (to - ch) * amount) << shift;
        }
        return out;
    }

    private static int radius(int w, int h) {
        return switch (Config.INSTANCE.shape) {
            case 1 -> 0;
            case 2 -> Math.min(Math.min(w, h) / 2, 12);
            default -> Math.min(3, Math.min(w, h) / 2);
        };
    }

    private static int inset(int r, int row) {
        double d = r - row - 0.5;
        return (int) Math.round(r - Math.sqrt(r * r - d * d));
    }

    /** Prostokąt w wybranym kształcie. */
    static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        int r = radius(w, h);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            ctx.fill(x + in, y + i, x + w - in, y + i + 1, color);
            ctx.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
    }

    private static void frame(DrawContext ctx, int w, int h, int color) {
        int r = radius(w, h);
        int previous = r == 0 ? 0 : inset(r, 0);
        ctx.fill(previous, 0, w - previous, 1, color);
        ctx.fill(previous, h - 1, w - previous, h, color);
        for (int i = 1; i < r; i++) {
            int in = inset(r, i);
            int end = Math.max(previous, in + 1);
            for (int y : new int[]{i, h - 1 - i}) {
                ctx.fill(in, y, end, y + 1, color);
                ctx.fill(w - end, y, w - in, y + 1, color);
            }
            previous = in;
        }
        ctx.fill(0, Math.max(r, 1), 1, h - Math.max(r, 1), color);
        ctx.fill(w - 1, Math.max(r, 1), w, h - Math.max(r, 1), color);
    }

    private static void panel(DrawContext ctx, int w, int h) {
        int alpha = Math.round(Config.INSTANCE.opacity * 255);
        round(ctx, 0, 0, w, h, (alpha << 24) | background());
        if (Config.INSTANCE.outline) frame(ctx, w, h, accent());
    }

    /** Ustawia pozycję i skalę modułu oraz zapamiętuje jego rozmiar na ekranie. */
    private static void begin(DrawContext ctx, Config.Module m, int w, int h) {
        float s = Config.INSTANCE.hudScale;
        m.w = Math.round(w * s);
        m.h = Math.round(h * s);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(m.x, m.y, 0);
        ctx.getMatrices().scale(s, s, 1);
    }

    public static void render(DrawContext ctx, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (!editing && (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()
                || mc.currentScreen instanceof EditScreen)) return;
        Config c = Config.INSTANCE;

        if (c.fps.on) box(ctx, c.fps, "FPS", String.valueOf(mc.getCurrentFps()));
        if (c.coords.on) box(ctx, c.coords, "XYZ", String.format("%d / %d / %d",
                mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
        if (c.direction.on) box(ctx, c.direction, "KIERUNEK", switch (mc.player.getHorizontalFacing()) {
            case NORTH -> "Północ -Z";
            case SOUTH -> "Południe +Z";
            case EAST -> "Wschód +X";
            case WEST -> "Zachód -X";
            default -> "?";
        });
        if (c.ping.on && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            box(ctx, c.ping, "PING", (entry == null ? 0 : entry.getLatency()) + " ms");
        }
        if (c.clock.on) box(ctx, c.clock, "CZAS", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (c.armor.on) armor(ctx, mc, c.armor, mc.player, "Zbroja", editing);
        if (c.target.on) {
            LivingEntity target = lookedAt(mc);
            armor(ctx, mc, c.target, target, target == null ? "Przeciwnik" : target.getName().getString(), editing);
        }
    }

    /** Żywa istota pod celownikiem, do 24 kratek. */
    private static LivingEntity lookedAt(MinecraftClient mc) {
        Vec3d start = mc.player.getEyePos();
        Vec3d end = start.add(mc.player.getRotationVec(1f).multiply(24));
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : mc.world.getEntities()) {
            if (entity == mc.player || !(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity
                    || entity.isInvisibleTo(mc.player) || !living.isAlive()) continue;
            var hit = entity.getBoundingBox().expand(0.2).raycast(start, end);
            if (hit.isPresent() && start.squaredDistanceTo(hit.get()) < bestDistance && mc.player.canSee(entity)) {
                bestDistance = start.squaredDistanceTo(hit.get());
                best = living;
            }
        }
        return best;
    }

    private static void box(DrawContext ctx, Config.Module m, String label, String value) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int lw = mc.textRenderer.getWidth(label);
        int w = lw + mc.textRenderer.getWidth(value) + 22;
        begin(ctx, m, w, 16);
        panel(ctx, w, 16);
        ctx.fill(4, 4, 6, 12, accent());
        ctx.drawText(mc.textRenderer, label, 10, 4, accent(), !light());
        ctx.drawText(mc.textRenderer, value, 16 + lw, 4, text(), !light());
        ctx.getMatrices().pop();
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Config.Module m,
                              LivingEntity owner, String title, boolean editing) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int count = 0;
        if (owner != null) {
            for (EquipmentSlot slot : slots) if (!owner.getEquippedStack(slot).isEmpty()) count++;
        }
        if (count == 0 && !editing) {
            m.w = 0;
            m.h = 0;
            return;
        }

        int w = Math.max(54, mc.textRenderer.getWidth(title) + 12);
        int h = 16 + Math.max(count, 1) * 18;
        begin(ctx, m, w, h);
        panel(ctx, w, h);
        ctx.drawText(mc.textRenderer, title, 6, 5, accent(), !light());
        int y = 15;
        if (count > 0) {
            for (EquipmentSlot slot : slots) {
                ItemStack stack = owner.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, 6, y);
                if (stack.isDamageable()) {
                    int left = stack.getMaxDamage() - stack.getDamage();
                    float ratio = (float) left / stack.getMaxDamage();
                    int color = ratio > 0.5f ? 0xFF16A34A : ratio > 0.2f ? 0xFFCA8A04 : 0xFFDC2626;
                    if (backgroundIndex() != 2) color = ratio > 0.5f ? 0xFF4ADE80 : ratio > 0.2f ? 0xFFFACC15 : 0xFFFCA5A5;
                    ctx.drawText(mc.textRenderer, String.valueOf(left), 26, y + 4, color, !light());
                }
                y += 18;
            }
        }
        ctx.getMatrices().pop();
    }
}
