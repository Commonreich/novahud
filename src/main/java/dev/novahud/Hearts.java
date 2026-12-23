package dev.novahud;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class Hearts {
    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.INSTANCE.hearts || mc.world == null || mc.player == null || mc.options.hudHidden) return;
        MatrixStack matrices = context.matrixStack();
        if (matrices == null || context.consumers() == null) return;

        Vec3d cam = context.camera().getPos();
        float delta = context.tickCounter().getTickDelta(false);

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity) continue;
            if (entity == mc.player || entity.isInvisibleTo(mc.player) || !living.isAlive()) continue;
            if (mc.player.squaredDistanceTo(entity) > 24 * 24 || !mc.player.canSee(entity)) continue;

            Vec3d pos = entity.getLerpedPos(delta);
            matrices.push();
            matrices.translate(pos.x - cam.x, pos.y + entity.getHeight() + 0.75 - cam.y, pos.z - cam.z);
            matrices.multiply(context.camera().getRotation());
            matrices.scale(0.025f, -0.025f, 0.025f);

            Text text = hearts(living);
            TextRenderer tr = mc.textRenderer;
            tr.draw(text, -tr.getWidth(text) / 2f, 0, 0xFFFFFFFF, false,
                    matrices.peek().getPositionMatrix(), context.consumers(),
                    TextRenderer.TextLayerType.NORMAL, 0x60000000, LightmapTextureManager.MAX_LIGHT_COORDINATE);
            matrices.pop();
        }
    }

    private static Text hearts(LivingEntity e) {
        float hp = e.getHealth();
        int max = MathHelper.ceil(e.getMaxHealth() / 2f);
        MutableText out = Text.empty();
        if (max > 10) {
            out.append(Text.literal(String.format("❤ %.0f/%.0f", hp, e.getMaxHealth())).withColor(0xFF4D5E));
        } else {
            int halves = MathHelper.ceil(hp);
            for (int i = 0; i < max; i++) {
                int color = halves >= i * 2 + 2 ? 0xFF3B4E : halves == i * 2 + 1 ? 0xFF9AA5 : 0x555560;
                out.append(Text.literal("❤").withColor(color));
            }
        }
        int extra = MathHelper.ceil(e.getAbsorptionAmount() / 2f);
        if (extra > 0) out.append(Text.literal(" +" + extra + "❤").withColor(0xFFD43B));
        return out;
    }
}
