package dev.novahud;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Hearts {
    private static final Identifier CONTAINER = texture("container");
    private static final Identifier FULL = texture("full");
    private static final Identifier HALF = texture("half");
    private static final Identifier GOLD = texture("absorbing_full");

    private static Identifier texture(String name) {
        return Identifier.ofVanilla("textures/gui/sprites/hud/heart/" + name + ".png");
    }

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
            draw(context, matrices.peek().getPositionMatrix(), living);
            matrices.pop();
        }
    }

    private static void draw(WorldRenderContext context, Matrix4f matrix, LivingEntity e) {
        int max = Math.min(MathHelper.ceil(e.getMaxHealth() / 2f), 20);
        int gold = Math.min(MathHelper.ceil(e.getAbsorptionAmount() / 2f), 10);
        // bardzo mocne moby: życie przeliczone na maksymalnie 20 serc
        float scale = Math.min(1f, 40f / e.getMaxHealth());
        int halves = MathHelper.ceil(e.getHealth() * scale);
        int total = max + gold;

        for (int i = 0; i < total; i++) {
            int row = i / 10;
            int inRow = Math.min(10, total - row * 10);
            float x = -(inRow * 8 + 1) / 2f + (i % 10) * 8;
            float y = -row * 10;
            heart(context, matrix, CONTAINER, x, y, 0);
            if (i >= max) heart(context, matrix, GOLD, x, y, 0.1f);
            else if (halves >= i * 2 + 2) heart(context, matrix, FULL, x, y, 0.1f);
            else if (halves == i * 2 + 1) heart(context, matrix, HALF, x, y, 0.1f);
        }
    }

    private static void heart(WorldRenderContext context, Matrix4f m, Identifier texture, float x, float y, float z) {
        VertexConsumer v = context.consumers().getBuffer(RenderLayer.getText(texture));
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        v.vertex(m, x, y, z).color(0xFFFFFFFF).texture(0, 0).light(light);
        v.vertex(m, x, y + 9, z).color(0xFFFFFFFF).texture(0, 1).light(light);
        v.vertex(m, x + 9, y + 9, z).color(0xFFFFFFFF).texture(1, 1).light(light);
        v.vertex(m, x + 9, y, z).color(0xFFFFFFFF).texture(1, 0).light(light);
    }
}
