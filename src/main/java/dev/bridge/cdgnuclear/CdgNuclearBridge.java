package dev.bridge.cdgnuclear;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(CdgNuclearBridge.MODID)
public class CdgNuclearBridge {
    public static final String MODID = "cdgnuclearbridge";

    public CdgNuclearBridge(IEventBus modBus, ModContainer container) {
        Registry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC);

        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::buildTabs);
        modBus.addListener((ModConfigEvent.Loading e) -> FluidMapper.invalidate());
        modBus.addListener((ModConfigEvent.Reloading e) -> FluidMapper.invalidate());

        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                Registry.BRIDGE_BE.get(),
                (be, side) -> be.handlerFor(side));
    }

    private void buildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(Registry.BRIDGE_ITEM);
        }
    }

    /** /fluidbridge dump - shows the fluid ids of both mods and which conversions are active. */
    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("fluidbridge")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("dump").executes(ctx -> {
                            var src = ctx.getSource();
                            src.sendSuccess(() -> Component.literal("== Fluids of createdieselgenerators / nuclearsq =="), false);
                            for (Fluid f : BuiltInRegistries.FLUID) {
                                var id = BuiltInRegistries.FLUID.getKey(f);
                                if (id.getNamespace().equals("createdieselgenerators")
                                        || id.getNamespace().equals("nuclearsq")) {
                                    src.sendSuccess(() -> Component.literal(" " + id), false);
                                }
                            }
                            src.sendSuccess(() -> Component.literal("== Active conversions =="), false);
                            for (String line : FluidMapper.describe()) {
                                src.sendSuccess(() -> Component.literal(" " + line), false);
                            }
                            return Command.SINGLE_SUCCESS;
                        })));
    }
}
