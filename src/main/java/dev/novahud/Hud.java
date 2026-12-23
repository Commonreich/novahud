package dev.novahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Hud {
    static final int ACCENT = 0xFF8B5CF6;

    public static void render(DrawContext ctx, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (!editing && (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()
                || mc.currentScreen instanceof EditScreen)) return;
        Config c = Config.INSTANCE;

        if (c.fps.on) box(ctx, c.fps, "FPS " + mc.getCurrentFps());
        if (c.coords.on) box(ctx, c.coords, String.format("XYZ %d %d %d",
                mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
        if (c.direction.on) box(ctx, c.direction, "Kierunek " + switch (mc.player.getHorizontalFacing()) {
            case NORTH -> "Północ (-Z)";
            case SOUTH -> "Południe (+Z)";
            case EAST -> "Wschód (+X)";
            case WEST -> "Zachód (-X)";
            default -> "?";
        });
        if (c.ping.on && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            box(ctx, c.ping, "Ping " + (entry == null ? 0 : entry.getLatency()) + " ms");
        }
        if (c.clock.on) box(ctx, c.clock, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (c.armor.on) armor(ctx, mc, c.armor, editing);
    }

    private static void box(DrawContext ctx, Config.Module m, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.textRenderer.getWidth(text) + 12;
        ctx.fill(m.x, m.y, m.x + w, m.y + 15, 0xA0101018);
        ctx.fill(m.x, m.y, m.x + 2, m.y + 15, ACCENT);
        ctx.drawText(mc.textRenderer, text, m.x + 7, m.y + 4, 0xFFFFFFFF, true);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Config.Module m, boolean editing) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ctx.fill(m.x, m.y, m.x + 76, m.y + 20, editing ? 0xA0101018 : 0x60101018);
        for (int i = 0; i < 4; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            int x = m.x + 2 + i * 18;
            ctx.drawItem(stack, x, m.y + 2);
            ctx.drawStackOverlay(mc.textRenderer, stack, x, m.y + 2);
        }
    }
}
