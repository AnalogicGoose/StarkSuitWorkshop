package com.starkworkshop.suits.client;

import com.starkworkshop.suits.Network;
import com.starkworkshop.suits.suit.SuitProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** The suit readout in the top left: suit, arc reactor power, altitude and airspeed. */
public final class SuitHud {
    private static final int CYAN = 0xFF60E8FF;
    private static final int LOW = 0xFFFF5040;

    private static Network.SuitStatus status;

    private SuitHud() {
    }

    public static void accept(Network.SuitStatus message) {
        status = message.profile() < 0 ? null : message;
    }

    static void clear() {
        status = null;
    }

    static void draw(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (status == null || player == null || minecraft.options.hideGui || minecraft.options.renderDebug) {
            return;
        }
        SuitProfile profile = SuitProfile.values()[status.profile()];
        int colour = status.power() < 20 ? LOW : CYAN;
        graphics.drawString(minecraft.font,
                Component.translatable("suit.starkworkshop." + profile.id), 6, 6, colour);
        graphics.fill(6, 18, 108, 25, 0x80000000);
        graphics.fill(7, 19, 7 + Math.round(status.power()), 24, colour);
        graphics.drawString(minecraft.font,
                Component.translatable("hud.starkworkshop.power", Math.round(status.power())), 112, 17, colour);

        double speed = player.position().subtract(player.xOld, player.yOld, player.zOld).length() * 20;
        graphics.drawString(minecraft.font, Component.translatable("hud.starkworkshop.flight",
                (int) Math.floor(player.getY()), Math.round(speed)), 6, 29, CYAN);
        if (status.shield()) {
            graphics.drawString(minecraft.font, Component.translatable("hud.starkworkshop.shield"), 6, 40, CYAN);
        }
    }
}
