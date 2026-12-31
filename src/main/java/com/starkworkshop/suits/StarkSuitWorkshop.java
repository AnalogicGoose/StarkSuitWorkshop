package com.starkworkshop.suits;

import com.starkworkshop.suits.lockon.LockOnServer;
import com.starkworkshop.suits.lockon.SuitProfile;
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
    }

    private void registerCommands(RegisterCommandsEvent event) {
        // Operators can try a suit's targeting without owning the suit.
        var lockOnTest = Commands.literal("lockon").requires(source -> source.hasPermission(2))
                .then(Commands.literal("off").executes(context -> testLockOn(context.getSource(), null)));
        for (SuitProfile profile : SuitProfile.values()) {
            lockOnTest.then(Commands.literal(profile.id)
                    .executes(context -> testLockOn(context.getSource(), profile)));
        }
        event.getDispatcher().register(Commands.literal("starkworkshop")
                .then(lockOnTest)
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

    private static int testLockOn(CommandSourceStack source, SuitProfile profile)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        LockOnServer.setTestProfile(source.getPlayerOrException(), profile);
        Component message = profile == null
                ? Component.translatable("command.starkworkshop.lockon.off")
                : Component.translatable("command.starkworkshop.lockon.on", profile.id);
        source.sendSuccess(() -> message, false);
        return 1;
    }

    private static Component detectionStatus(boolean loaded) {
        return Component.translatable(loaded
                ? "command.starkworkshop.detected"
                : "command.starkworkshop.absent");
    }
}
