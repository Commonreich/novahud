package dev.novahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import java.util.List;
import java.util.function.BooleanSupplier;

public class MenuScreen extends Screen {
    private record Card(String name, Item icon, BooleanSupplier state, Runnable toggle) {}

    private static final int W = 300, H = 216;
    private final List<Card> cards;
    private final float[] anim;
    private static boolean looks = false;
    private int slider = -1;
    private float pendingSize;

    public MenuScreen() {
        super(Text.literal("NovaHUD"));
        Config c = Config.INSTANCE;
        cards = List.of(
                card("FPS", Items.REDSTONE, c.fps), card("Koordy", Items.FILLED_MAP, c.coords),
                card("Kierunek", Items.COMPASS, c.direction), card("Ping", Items.ENDER_PEARL, c.ping),
                card("Zegar", Items.CLOCK, c.clock), card("Zbroja", Items.DIAMOND_CHESTPLATE, c.armor),
                card("Przeciwnik", Items.IRON_SWORD, c.target),
                new Card("Niski ogień", Items.FLINT_AND_STEEL, () -> c.lowFire, () -> c.lowFire = !c.lowFire),
                new Card("Serduszka", Items.GOLDEN_APPLE, () -> c.hearts, () -> c.hearts = !c.hearts));
        anim = new float[cards.size()];
        for (int i = 0; i < anim.length; i++) anim[i] = cards.get(i).state().getAsBoolean() ? 1 : 0;
    }

    private static Card card(String name, Item icon, Config.Module m) {
        return new Card(name, icon, () -> m.on, () -> m.on = !m.on);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int cardX(int i) { return left() + 10 + (i % 2) * 143; }
    private int cardY(int i) { return top() + 38 + (i / 2) * 29; }
    private int themeX(int i) { return left() + 170 + i * 17; }

    private static int onAccent() {
        int a = Hud.accent();
        int brightness = ((a >> 16) & 255) * 3 + ((a >> 8) & 255) * 6 + (a & 255);
        return brightness > 1000 ? 0xFF111827 : 0xFFFFFFFF;
    }

    private float scale() {
        return Math.min(0.5f + 0.5f * Config.INSTANCE.menuSize,
                Math.min((width - 4f) / W, (height - 4f) / H));
    }

    private double local(double v, int size) {
        return (v - size / 2.0) / scale() + size / 2.0;
    }

    private int rowY(int i) { return top() + 36 + i * 20; }

    private void row(DrawContext ctx, int i, String name, String value) {
        int y = rowY(i);
        ctx.drawTextWithShadow(textRenderer, name, left() + 14, y + 5, Hud.text());
        Hud.round(ctx, left() + 150, y, 136, 18, Hud.surface(0.16f));
        ctx.drawCenteredTextWithShadow(textRenderer, value, left() + 218, y + 5, Hud.text());
    }

    private void slider(DrawContext ctx, int i, String name, float fill, int percent) {
        int y = rowY(i);
        ctx.drawTextWithShadow(textRenderer, name, left() + 14, y + 5, Hud.text());
        Hud.round(ctx, left() + 150, y, 136, 18, Hud.surface(0.16f));
        ctx.fill(left() + 152, y + 14, left() + 152 + Math.round(132 * fill), y + 16, Hud.accent());
        ctx.drawCenteredTextWithShadow(textRenderer, percent + "%", left() + 218, y + 4, Hud.text());
    }

    private void setSlider(double mx) {
        Config c = Config.INSTANCE;
        float f = MathHelper.clamp((float) (mx - left() - 152) / 132f, 0, 1);
        if (slider == 6) pendingSize = f;
        if (slider == 4) c.opacity = f;
        if (slider == 5) c.hudScale = Math.round((0.5f + f * 1.5f) * 20) / 20f;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x90000000, 0xD0000000);
        int l = left(), t = top(), accent = Hud.accent();
        float s = scale();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height / 2f, 0);
        ctx.getMatrices().scale(s, s, 1);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0);
        mouseX = (int) local(mouseX, width);
        mouseY = (int) local(mouseY, height);
        Hud.round(ctx, l - 1, t - 1, W + 2, H + 2, (accent & 0x00FFFFFF) | 0x80000000);
        Hud.round(ctx, l, t, W, H, 0xFF000000 | Hud.background());
        ctx.drawTextWithShadow(textRenderer, "NOVA", l + 12, t + 12, accent);
        ctx.drawTextWithShadow(textRenderer, "HUD", l + 14 + textRenderer.getWidth("NOVA"), t + 12, Hud.text());
        String[] tabs = {"Moduły", "Wygląd"};
        for (int i = 0; i < 2; i++) {
            Hud.round(ctx, l + 160 + i * 66, t + 7, 62, 18, looks == (i == 1) ? accent : Hud.surface(0.16f));
            ctx.drawCenteredTextWithShadow(textRenderer, tabs[i], l + 191 + i * 66, t + 12, looks == (i == 1) ? onAccent() : Hud.text());
        }
        ctx.fill(l + 10, t + 29, l + W - 10, t + 30, accent);

        if (looks) {
            Config c = Config.INSTANCE;
            row(ctx, 0, "Motyw", Hud.BACKGROUND_NAMES[Hud.backgroundIndex()]);
            row(ctx, 1, "Kształt", new String[]{"Zaokrąglony", "Kwadratowy", "Okrągły"}[Math.floorMod(c.shape, 3)]);
            row(ctx, 2, "Obwódka HUD", c.outline ? "Włączona" : "Wyłączona");
            ctx.drawTextWithShadow(textRenderer, "Kolor", l + 14, rowY(3) + 5, Hud.text());
            for (int i = 0; i < Hud.THEMES.length; i++) {
                if (Hud.THEMES[i] == accent) Hud.round(ctx, themeX(i) - 2, rowY(3), 18, 18, 0xFFFFFFFF);
                Hud.round(ctx, themeX(i), rowY(3) + 2, 14, 14, Hud.THEMES[i]);
            }
            slider(ctx, 4, "Krycie tła HUD", c.opacity, Math.round(c.opacity * 100));
            slider(ctx, 5, "Wielkość HUD", (c.hudScale - 0.5f) / 1.5f, Math.round(c.hudScale * 100));
            row(ctx, 7, "Kolor wartości", Hud.VALUE_NAMES[Hud.valueIndex()]);
            float size = slider == 6 ? pendingSize : c.menuSize;
            slider(ctx, 6, "Wielkość menu", size, Math.round(size * 100));
            ctx.getMatrices().pop();
            return;
        }

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = cardX(i), y = cardY(i);
            boolean on = card.state().getAsBoolean();
            anim[i] = MathHelper.lerp(MathHelper.clamp(delta * 0.6f, 0, 1), anim[i], on ? 1f : 0f);
            boolean hover = inside(mouseX, mouseY, x, y, 137, 26);
            Hud.round(ctx, x, y, 137, 26, hover ? Hud.surface(0.18f) : Hud.surface(0.09f));
            if (on) ctx.fill(x, y + 6, x + 2, y + 22, accent);
            ctx.drawItem(new ItemStack(card.icon()), x + 8, y + 6);
            ctx.drawTextWithShadow(textRenderer, card.name(), x + 30, y + 10, Hud.text());
            Hud.round(ctx, x + 105, y + 9, 24, 11, on ? accent : 0xFF6B7280);
            int knob = x + 106 + Math.round(anim[i] * 13);
            Hud.round(ctx, knob, y + 10, 9, 9, on ? onAccent() : 0xFFFFFFFF);
        }

        int by = t + H - 24;
        boolean hover = inside(mouseX, mouseY, l + 10, by, W - 20, 18);
        Hud.round(ctx, l + 10, by, W - 20, 18, hover ? accent : Hud.surface(0.16f));
        ctx.drawCenteredTextWithShadow(textRenderer, "Edytuj układ HUD", width / 2, by + 5, hover ? onAccent() : Hud.text());
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        mx = local(mx, width);
        my = local(my, height);
        Config c = Config.INSTANCE;
        for (int i = 0; i < 2; i++) {
            if (inside(mx, my, left() + 160 + i * 66, top() + 7, 62, 18)) {
                looks = i == 1;
                return true;
            }
        }
        if (looks) {
            for (int i = 0; i < Hud.THEMES.length; i++) {
                if (inside(mx, my, themeX(i), rowY(3) + 2, 14, 14)) c.theme = i;
            }
            for (int i = 0; i < 8; i++) {
                if (i == 3 || !inside(mx, my, left() + 150, rowY(i), 136, 18)) continue;
                if (i == 0) c.background = (c.background + 1) % Hud.BACKGROUNDS.length;
                if (i == 1) c.shape = (c.shape + 1) % 3;
                if (i == 2) c.outline = !c.outline;
                if (i == 7) c.valueColor = (c.valueColor + 1) % Hud.VALUE_COLORS.length;
                if (i >= 4 && i <= 6) {
                    pendingSize = c.menuSize;
                    slider = i;
                    setSlider(mx);
                }
            }
            Config.save();
            return true;
        }
        for (int i = 0; i < cards.size(); i++) {
            if (inside(mx, my, cardX(i), cardY(i), 137, 26)) {
                cards.get(i).toggle().run();
                Config.save();
                return true;
            }
        }
        if (inside(mx, my, left() + 10, top() + H - 24, W - 20, 18)) {
            client.setScreen(new EditScreen());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double deltaX, double deltaY) {
        if (slider < 0) return false;
        setSlider(local(mx, width));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (slider == 6) Config.INSTANCE.menuSize = pendingSize;
        if (slider >= 0) Config.save();
        slider = -1;
        return true;
    }

    @Override
    public boolean shouldPause() { return false; }
}
