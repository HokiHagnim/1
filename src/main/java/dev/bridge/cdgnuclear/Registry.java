package dev.bridge.cdgnuclear;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Registry {
    private Registry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CdgNuclearBridge.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CdgNuclearBridge.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CdgNuclearBridge.MODID);

    public static final DeferredBlock<FluidBridgeBlock> BRIDGE = BLOCKS.register("fluid_bridge",
            () -> new FluidBridgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> BRIDGE_ITEM = ITEMS.registerSimpleBlockItem("fluid_bridge", BRIDGE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidBridgeBlockEntity>> BRIDGE_BE =
            BLOCK_ENTITIES.register("fluid_bridge",
                    () -> BlockEntityType.Builder.of(FluidBridgeBlockEntity::new, BRIDGE.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }
}
