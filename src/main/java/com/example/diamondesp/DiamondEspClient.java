package com.example.diamondesp;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class DiamondEspClient implements ClientModInitializer {
    private static final int RADIUS = 32;
    private static final int SCAN_INTERVAL = 20;

    private static volatile List<BlockPos> found = new ArrayList<>();
    private static boolean enabled = true;
    private static int tick = 0;
    private static KeyMapping toggleKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.diamondesp.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J,
                KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.consumeClick()) {
                enabled = !enabled;
                if (mc.player != null)
                    mc.player.displayClientMessage(Component.literal("Diamond ESP: " + (enabled ? "ACIK" : "KAPALI")), true);
            }
            if (!enabled || mc.level == null || mc.player == null) return;
            if (++tick % SCAN_INTERVAL != 0) return;
            scan(mc);
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            PoseStack pose = ctx.matrices();
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            VertexConsumer vc = ctx.consumers().getBuffer(EspRenderTypes.LINES_NO_DEPTH);
            for (BlockPos p : found) {
                AABB box = new AABB(p).move(-cam.x, -cam.y, -cam.z);
                ShapeRenderer.renderLineBox(pose, vc, box, 0.1f, 0.4f, 1.0f, 1.0f);
            }
        });
    }

    private static void scan(Minecraft mc) {
        List<BlockPos> result = new ArrayList<>();
        BlockPos c = mc.player.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int minY = Math.max(mc.level.getMinY(), c.getY() - RADIUS);
        int maxY = Math.min(mc.level.getMaxY(), c.getY() + RADIUS);
        for (int x = c.getX() - RADIUS; x <= c.getX() + RADIUS; x++)
            for (int z = c.getZ() - RADIUS; z <= c.getZ() + RADIUS; z++) {
                if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
                for (int y = minY; y <= maxY; y++) {
                    BlockState s = mc.level.getBlockState(m.set(x, y, z));
                    if (s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE))
                        result.add(new BlockPos(x, y, z));
                }
            }
        found = result;
    }
}
