package com.starkworkshop.suits;

import com.starkworkshop.suits.lockon.LockOnServer;
import com.starkworkshop.suits.suit.SuitProfile;
import com.starkworkshop.suits.suit.SuitServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod(StarkSuitWorkshop.MOD_ID)
public final class StarkSuitWorkshop {
    public static final String MOD_ID = "starkworkshop";

    public StarkSuitWorkshop() {
        Network.register();
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(LockOnServer::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(LockOnServer::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(SuitServer::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(SuitServer::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(SuitServer::onHurt);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        // Operators can try a suit's abilities without owning the suit.
        var suitTest = Commands.literal("suit").requires(source -> source.hasPermission(2))
                .then(Commands.literal("off").executes(context -> testSuit(context.getSource(), null)));
        for (SuitProfile profile : SuitProfile.values()) {
            suitTest.then(Commands.literal(profile.id)
                    .executes(context -> testSuit(context.getSource(), profile)));
        }
        event.getDispatcher().register(Commands.literal("starkworkshop")
                .then(suitTest)
                .then(Commands.literal("status").executes(context -> {
                    ModList mods = ModList.get();
                    Component satsu = detectionStatus(mods.isLoaded("satsu_iron_man_addon"));
                    Component palladium = detectionStatus(mods.isLoaded("palladium"));
                    context.getSource().sendSuccess(
                            () -> Component.translatable("command.starkworkshop.status", satsu, palladium),
                            false);
                    return 1;
                })));
    }

    private static int testSuit(CommandSourceStack source, SuitProfile profile)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        SuitServer.setTestProfile(source.getPlayerOrException(), profile);
        Component message = profile == null
                ? Component.translatable("command.starkworkshop.suit.off")
                : Component.translatable("command.starkworkshop.suit.on", profile.id);
        source.sendSuccess(() -> message, false);
        return 1;
    }

    private static Component detectionStatus(boolean loaded) {
        return Component.translatable(loaded
                ? "command.starkworkshop.detected"
                : "command.starkworkshop.absent");
    }
}
