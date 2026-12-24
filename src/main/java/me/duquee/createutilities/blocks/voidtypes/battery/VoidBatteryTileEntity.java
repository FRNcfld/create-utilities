package me.duquee.createutilities.blocks.voidtypes.battery;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.CreateUtilitiesClient;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.lang.LangBuilder;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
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
import net.minecraftforge.energy.IEnergyStorage;
import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VoidBatteryTileEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	VoidLinkBehaviour link;

	// 稳定的能力包装：内部动态解析当前 NetworkKey 对应的电池
	private final IEnergyStorage energyStorage = new IEnergyStorage() {
		@Override
		public int receiveEnergy(int maxReceive, boolean simulate) {
			return getBattery().receiveEnergy(maxReceive, simulate);
		}

		@Override
		public int extractEnergy(int maxExtract, boolean simulate) {
			return getBattery().extractEnergy(maxExtract, simulate);
		}

		@Override
		public int getEnergyStored() {
			return getBattery().getEnergyStored();
		}

		@Override
		public int getMaxEnergyStored() {
			return getBattery().getMaxEnergyStored();
		}

		@Override
		public boolean canExtract() {
			return getBattery().canExtract();
		}

		@Override
		public boolean canReceive() {
			return getBattery().canReceive();
		}
	};
	private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);

	public VoidBatteryTileEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	public void createLink() {

		Triple<VoidLinkSlot, VoidLinkSlot, VoidLinkSlot> slots = VoidLinkSlot.makeSlots(
				index -> new VoidLinkSlot(index,
						state -> state.getValue(VoidBatteryBlock.FACING),
						VecHelper.voxelSpace(5.5F, 10.5F, -.001F)));

		link = new VoidLinkBehaviour(this, slots);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		createLink();
		behaviours.add(link);
	}

	private boolean hasPersistentData() {
		return level != null && !level.isClientSide;
	}

	private static VoidBatteryData getPersistentStorageData() {
		return CreateUtilities.VOID_BATTERIES_DATA;
	}

	public VoidBattery getBattery() {
		if (hasPersistentData() && CreateUtilities.VOID_BATTERIES_DATA != null) {
			VoidBattery battery = getPersistentStorageData().computeStorageIfAbsent(link.getNetworkKey());
			battery.setLastDimension(level.dimension());
			return battery;
		}
		return CreateUtilitiesClient.VOID_BATTERIES.computeStorageIfAbsent(link.getNetworkKey());
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ENERGY) {
			return energyCapability.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		energyCapability.invalidate();
	}

	public boolean isOwner(Player player) {
		return link == null || link.isOwner(player);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (clientPacket) getBattery().deserializeNBT(tag.getCompound("Battery"));
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		if (clientPacket) tag.put("Battery", getBattery().serializeNBT());
		super.write(tag, clientPacket);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {

		VoidBattery battery = getBattery();

		new LangBuilder(CreateUtilities.ID)
				.translate("tooltip.void_battery.header")
				.forGoggles(tooltip);

		new LangBuilder(CreateUtilities.ID)
				.translate("tooltip.void_battery.energy")
				.style(ChatFormatting.GRAY)
				.forGoggles(tooltip, 1);

		new LangBuilder(CreateUtilities.ID)
				.add(new LangBuilder(CreateUtilities.ID)
						.text(battery.getEnergyStored() + "fe")
						.style(ChatFormatting.GOLD))
				.add(new LangBuilder(CreateUtilities.ID)
						.text(" / ")
						.style(ChatFormatting.GRAY))
				.add(new LangBuilder(CreateUtilities.ID)
						.text(battery.getMaxEnergyStored() + "fe")
						.style(ChatFormatting.DARK_GRAY))
				.forGoggles(tooltip, 1);

		return true;
	}

}
