package dev.bridge.cdgnuclear;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class FluidBridgeBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4000;

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IFluidHandler inputHandler = new InputHandler();
    private final IFluidHandler outputHandler = new OutputHandler();

    public FluidBridgeBlockEntity(BlockPos pos, BlockState state) {
        super(Registry.BRIDGE_BE.get(), pos, state);
    }

    public FluidTank getTank() {
        return tank;
    }

    /** Output side (front) = drain only. Every other side = fill only (with conversion). */
    public IFluidHandler handlerFor(@Nullable Direction side) {
        Direction front = getBlockState().getValue(FluidBridgeBlock.FACING);
        return side == front ? outputHandler : inputHandler;
    }

    public void serverTick() {
        if (level == null || (level.getGameTime() & 1L) != 0L) {
            return;
        }
        Direction front = getBlockState().getValue(FluidBridgeBlock.FACING);
        int step = BridgeConfig.TRANSFER_MB.get();

        // 1) actively pull from the block behind us (machine output ports, tanks)
        if (BridgeConfig.PULL_FROM_BACK.get()) {
            Direction back = front.getOpposite();
            int space = tank.getCapacity() - tank.getFluidAmount();
            if (space > 0) {
                IFluidHandler source = level.getCapability(
                        Capabilities.FluidHandler.BLOCK, worldPosition.relative(back), front);
                if (source != null) {
                    FluidStack peek = source.drain(Math.min(space, step), IFluidHandler.FluidAction.SIMULATE);
                    if (!peek.isEmpty()) {
                        Fluid target = FluidMapper.target(peek.getFluid());
                        if (target != null && canHold(target)) {
                            FluidStack taken = source.drain(peek.copy(), IFluidHandler.FluidAction.EXECUTE);
                            if (!taken.isEmpty()) {
                                tank.fill(new FluidStack(target, taken.getAmount()), IFluidHandler.FluidAction.EXECUTE);
                            }
                        }
                    }
                }
            }
        }

        // 2) push the converted fluid out of the front
        if (!tank.isEmpty()) {
            IFluidHandler out = level.getCapability(
                    Capabilities.FluidHandler.BLOCK, worldPosition.relative(front), front.getOpposite());
            if (out != null) {
                FluidStack offer = tank.getFluid().copyWithAmount(Math.min(tank.getFluidAmount(), step));
                int accepted = out.fill(offer, IFluidHandler.FluidAction.EXECUTE);
                if (accepted > 0) {
                    tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    private boolean canHold(Fluid fluid) {
        return tank.isEmpty() || tank.getFluid().getFluid() == fluid;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    // ---------------------------------------------------------------- handlers

    private class InputHandler implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
        @Override public int getTankCapacity(int t) { return tank.getCapacity(); }

        @Override
        public boolean isFluidValid(int t, FluidStack stack) {
            return !stack.isEmpty() && FluidMapper.target(stack.getFluid()) != null;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }
            Fluid target = FluidMapper.target(resource.getFluid());
            if (target == null || !canHold(target)) {
                return 0;
            }
            int amount = Math.min(tank.getCapacity() - tank.getFluidAmount(), resource.getAmount());
            if (amount <= 0) {
                return 0;
            }
            if (action.execute()) {
                tank.fill(new FluidStack(target, amount), FluidAction.EXECUTE);
            }
            return amount;
        }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }

    private class OutputHandler implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
        @Override public int getTankCapacity(int t) { return tank.getCapacity(); }
        @Override public boolean isFluidValid(int t, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.getFluid() != tank.getFluid().getFluid()) {
                return FluidStack.EMPTY;
            }
            return tank.drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }
}
