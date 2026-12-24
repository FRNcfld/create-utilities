package me.duquee.createutilities.blocks.voidtypes.tank;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.CreateUtilitiesClient;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VoidTankTileEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	VoidLinkBehaviour link;

	// 稳定的能力包装：内部动态解析当前 NetworkKey 对应的存储，
	// 这样修改频率/所有者后，已连接管道持有的能力引用仍能操作新网络。
	private final IFluidHandler fluidHandler = new IFluidHandler() {
		@Override
		public int getTanks() {
			return getFluidStorage().getTanks();
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return getFluidStorage().getFluidInTank(tank);
		}

		@Override
		public int getTankCapacity(int tank) {
			return getFluidStorage().getTankCapacity(tank);
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return getFluidStorage().isFluidValid(tank, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return getFluidStorage().fill(resource, action);
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return getFluidStorage().drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return getFluidStorage().drain(maxDrain, action);
		}
	};
	private final LazyOptional<IFluidHandler> fluidHandlerCapability = LazyOptional.of(() -> fluidHandler);

	public VoidTankTileEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		createLink();
		behaviours.add(link);
	}

	public void createLink() {

		Triple<VoidLinkSlot, VoidLinkSlot, VoidLinkSlot> slots = VoidLinkSlot.makeSlots(
				index -> new VoidLinkSlot(index,
						state -> Direction.DOWN,
						VecHelper.voxelSpace(5.5F, 10.5F, -.001F)) );

		link = new VoidLinkBehaviour(this, slots);
	}

	public FluidTank getFluidStorage() {
		if (level != null && !level.isClientSide && CreateUtilities.VOID_TANKS_DATA != null) {
			VoidTank tank = CreateUtilities.VOID_TANKS_DATA.computeStorageIfAbsent(link.getNetworkKey());
			tank.setLastDimension(level.dimension());
			return tank;
		}
		return CreateUtilitiesClient.VOID_TANKS.computeStorageIfAbsent(link.getNetworkKey());
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			return fluidHandlerCapability.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		fluidHandlerCapability.invalidate();
	}

	public boolean isOwner(Player player) {
		return link == null || link.isOwner(player);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (clientPacket) getFluidStorage().readFromNBT(tag.getCompound("Tank"));
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		if (clientPacket) tag.put("Tank", getFluidStorage().writeToNBT(new CompoundTag()));
		super.write(tag, clientPacket);
	}

	public boolean isClosed() {
		return getBlockState().getValue(VoidTankBlock.CLOSED);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return containedFluidTooltip(tooltip, isPlayerSneaking, getCapability(ForgeCapabilities.FLUID_HANDLER));
	}
}
