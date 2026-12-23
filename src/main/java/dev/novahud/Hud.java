package dev.novahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Hud {
    static final int[] THEMES = {0xFF8B5CF6, 0xFF06B6D4, 0xFF22C55E, 0xFFF43F5E, 0xFFF59E0B};

    static int accent() {
        return THEMES[Math.floorMod(Config.INSTANCE.theme, THEMES.length)];
    }

    static final int[] BACKGROUNDS = {0x14141F, 0x000000};

    static int background() {
        return BACKGROUNDS[Math.floorMod(Config.INSTANCE.background, BACKGROUNDS.length)];
    }

    /** Prostokąt w wybranym kształcie (kwadratowy albo zaokrąglony). */
    static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        if (Config.INSTANCE.square) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x + 2, y, x + w - 2, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static void frame(DrawContext ctx, int w, int h, int color) {
        int c = Config.INSTANCE.square ? 0 : 2;
        ctx.fill(c, 0, w - c, 1, color);
        ctx.fill(c, h - 1, w - c, h, color);
        ctx.fill(0, Math.max(c, 1), 1, h - Math.max(c, 1), color);
        ctx.fill(w - 1, Math.max(c, 1), w, h - Math.max(c, 1), color);
        if (c > 0) {
            ctx.fill(1, 1, 2, 2, color);
            ctx.fill(w - 2, 1, w - 1, 2, color);
            ctx.fill(1, h - 2, 2, h - 1, color);
            ctx.fill(w - 2, h - 2, w - 1, h - 1, color);
        }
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
        if (c.armor.on) armor(ctx, mc, c.armor, editing);
    }

    private static void box(DrawContext ctx, Config.Module m, String label, String value) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int lw = mc.textRenderer.getWidth(label);
        int w = lw + mc.textRenderer.getWidth(value) + 22;
        begin(ctx, m, w, 16);
        panel(ctx, w, 16);
        ctx.fill(4, 4, 6, 12, accent());
        ctx.drawText(mc.textRenderer, label, 10, 4, accent(), true);
        ctx.drawText(mc.textRenderer, value, 16 + lw, 4, 0xFFF9FAFB, true);
        ctx.getMatrices().pop();
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Config.Module m, boolean editing) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int count = 0;
        for (EquipmentSlot slot : slots) if (!mc.player.getEquippedStack(slot).isEmpty()) count++;
        int h = Math.max(count, 1) * 18 + 4;
        if (count == 0 && !editing) {
            m.w = 0;
            m.h = 0;
            return;
        }

        begin(ctx, m, 54, h);
        panel(ctx, 54, h);
        if (count == 0) ctx.drawText(mc.textRenderer, "Zbroja", 8, 7, accent(), true);
        int y = 3;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, 4, y);
            if (stack.isDamageable()) {
                int left = stack.getMaxDamage() - stack.getDamage();
                float ratio = (float) left / stack.getMaxDamage();
                int color = ratio > 0.5f ? 0xFF4ADE80 : ratio > 0.2f ? 0xFFFACC15 : 0xFFF87171;
                ctx.drawText(mc.textRenderer, String.valueOf(left), 24, y + 4, color, true);
            }
            y += 18;
        }
        ctx.getMatrices().pop();
    }
}
