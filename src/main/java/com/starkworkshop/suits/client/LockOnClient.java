package com.starkworkshop.suits.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starkworkshop.suits.Network;
import com.starkworkshop.suits.StarkSuitWorkshop;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import java.util.EnumMap;
import java.util.Map;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

/** Key bindings and the helmet HUD for lock-on. */
@Mod.EventBusSubscriber(modid = StarkSuitWorkshop.MOD_ID, value = Dist.CLIENT)
public final class LockOnClient {
    private static final String CATEGORY = "key.categories.starkworkshop";
    private static final Map<Network.Ability, KeyMapping> KEYS = new EnumMap<>(Network.Ability.class);

    static {
        bind(Network.Ability.LOCK, "lock", GLFW.GLFW_KEY_R);
        bind(Network.Ability.REPULSOR, "fire", GLFW.GLFW_KEY_G);
        bind(Network.Ability.UNIBEAM, "unibeam", GLFW.GLFW_KEY_V);
        bind(Network.Ability.MISSILES, "missiles", GLFW.GLFW_KEY_B);
        bind(Network.Ability.SHIELD, "shield", GLFW.GLFW_KEY_N);
        bind(Network.Ability.SUIT_UP, "suit_up", GLFW.GLFW_KEY_H);
    }

    private static void bind(Network.Ability ability, String name, int key) {
        KEYS.put(ability, new KeyMapping("key.starkworkshop." + name, InputConstants.Type.KEYSYM, key, CATEGORY));
    }

    private static final int ACQUIRING = 0xFFFFC040;
    private static final int LOCKED = 0xFFFF3030;
    private static final int LEAD = 0xFF40E0FF;

    private static Network.LockState state;
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static Vec3 cameraPosition = Vec3.ZERO;

    private LockOnClient() {
    }

    public static void accept(Network.LockState message) {
        state = message.entityId() < 0 ? null : message;
    }

    @Mod.EventBusSubscriber(modid = StarkSuitWorkshop.MOD_ID, value = Dist.CLIENT,
            bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            KEYS.values().forEach(event::register);
        }

        @SubscribeEvent
        public static void registerOverlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("lockon", (gui, graphics, partialTick, width, height) ->
                    draw(graphics, partialTick, width, height));
            event.registerAboveAll("suit", (gui, graphics, partialTick, width, height) ->
                    SuitHud.draw(graphics));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        KEYS.forEach((ability, key) -> {
            while (key.consumeClick()) {
                Network.sendAction(ability);
            }
        });
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = null;
        SuitHud.clear();
    }

    /** Remembers the camera so the HUD can place markers over points in the world. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
        cameraPosition = event.getCamera().getPosition();
    }

    private static void draw(GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (state == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        boolean locked = state.progress() >= 1;
        // Follow the rendered entity when the client has it, which is smoother than the last packet.
        Entity entity = minecraft.level.getEntity(state.entityId());
        Vec3 target = entity == null ? state.target()
                : entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0);

        int[] at = project(target, width, height);
        if (at != null) {
            // The bracket closes in as the lock builds.
            int size = 10 + Math.round((1 - state.progress()) * 16);
            int colour = locked ? LOCKED : ACQUIRING;
            bracket(graphics, at[0], at[1], size, colour);
            Component label = Component.translatable(
                    locked ? "hud.starkworkshop.locked" : "hud.starkworkshop.acquiring",
                    Math.round(cameraPosition.distanceTo(target)));
            graphics.drawCenteredString(minecraft.font, label, at[0], at[1] + size + 4, colour);
        }
        int[] lead = locked ? project(state.lead(), width, height) : null;
        if (lead != null) {
            graphics.fill(lead[0] - 3, lead[1], lead[0] + 4, lead[1] + 1, LEAD);
            graphics.fill(lead[0], lead[1] - 3, lead[0] + 1, lead[1] + 4, LEAD);
        }
    }

    /** Screen position of a world point, or null when it is behind the camera. */
    private static int[] project(Vec3 point, int width, int height) {
        Vec3 relative = point.subtract(cameraPosition);
        Vector4f clip = new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1)
                .mul(VIEW_PROJECTION);
        if (clip.w() <= 0) {
            return null;
        }
        return new int[] {
                Math.round((clip.x() / clip.w() + 1) * width / 2),
                Math.round((1 - clip.y() / clip.w()) * height / 2)
        };
    }

    private static void bracket(GuiGraphics graphics, int x, int y, int size, int colour) {
        int arm = size / 2;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int cx = x + sx * size;
                int cy = y + sy * size;
                graphics.fill(Math.min(cx, cx - sx * arm), cy, Math.max(cx, cx - sx * arm) + 1, cy + 1, colour);
                graphics.fill(cx, Math.min(cy, cy - sy * arm), cx + 1, Math.max(cy, cy - sy * arm) + 1, colour);
            }
        }
    }
}
