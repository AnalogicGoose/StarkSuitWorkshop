package com.starkworkshop.suits;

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
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("starkworkshop")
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

    private static Component detectionStatus(boolean loaded) {
        return Component.translatable(loaded
                ? "command.starkworkshop.detected"
                : "command.starkworkshop.absent");
    }
}
