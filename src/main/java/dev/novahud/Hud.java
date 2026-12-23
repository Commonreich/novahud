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

    /** Prostokąt z zaokrąglonymi rogami. */
    static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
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
        m.w = lw + mc.textRenderer.getWidth(value) + 22;
        m.h = 16;
        round(ctx, m.x, m.y, m.w, m.h, 0xB80D0D14);
        ctx.fill(m.x + 4, m.y + 4, m.x + 6, m.y + 12, accent());
        ctx.drawText(mc.textRenderer, label, m.x + 10, m.y + 4, accent(), true);
        ctx.drawText(mc.textRenderer, value, m.x + 16 + lw, m.y + 4, 0xFFF9FAFB, true);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Config.Module m, boolean editing) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int count = 0;
        for (EquipmentSlot slot : slots) if (!mc.player.getEquippedStack(slot).isEmpty()) count++;
        m.w = 54;
        m.h = Math.max(count, 1) * 18 + 4;
        if (count == 0 && !editing) return;

        round(ctx, m.x, m.y, m.w, m.h, 0xB80D0D14);
        if (count == 0) {
            ctx.drawText(mc.textRenderer, "Zbroja", m.x + 8, m.y + 7, accent(), true);
            return;
        }
        int y = m.y + 3;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, m.x + 4, y);
            if (stack.isDamageable()) {
                int left = stack.getMaxDamage() - stack.getDamage();
                float ratio = (float) left / stack.getMaxDamage();
                int color = ratio > 0.5f ? 0xFF4ADE80 : ratio > 0.2f ? 0xFFFACC15 : 0xFFF87171;
                ctx.drawText(mc.textRenderer, String.valueOf(left), m.x + 24, y + 4, color, true);
            }
            y += 18;
        }
    }
}
