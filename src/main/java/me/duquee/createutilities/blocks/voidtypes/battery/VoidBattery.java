package me.duquee.createutilities.blocks.voidtypes.battery;

import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import me.duquee.createutilities.config.CUConfig;
import me.duquee.createutilities.networking.VoidSyncManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.energy.EnergyStorage;
import org.jetbrains.annotations.Nullable;

public class VoidBattery extends EnergyStorage {

	private final NetworkKey key;

	@Nullable
	private ResourceKey<Level> lastDimension;

	public VoidBattery(NetworkKey key) {
		super(CUConfig.voidBatteryCapacity(),
				CUConfig.voidBatteryTransferSpeed(),
				CUConfig.voidBatteryTransferSpeed());
		this.key = key;
	}

	public NetworkKey getKey() {
		return key;
	}

	@Nullable
	public ResourceKey<Level> getLastDimension() {
		return lastDimension;
	}

	public void setLastDimension(@Nullable ResourceKey<Level> lastDimension) {
		this.lastDimension = lastDimension;
	}

	public boolean isEmpty() {
		return energy == 0;
	}

	@Override
	public int receiveEnergy(int maxReceive, boolean simulate) {
		int inserted = super.receiveEnergy(maxReceive, simulate);
		if (!simulate && inserted != 0) onContentsChanged();
		return inserted;
	}

	@Override
	public int extractEnergy(int maxExtract, boolean simulate) {
		int extracted = super.extractEnergy(maxExtract, simulate);
		if (!simulate && extracted != 0) onContentsChanged();
		return extracted;
	}

	private void onContentsChanged() {
		if (CreateUtilities.VOID_BATTERIES_DATA != null) CreateUtilities.VOID_BATTERIES_DATA.setDirty();
		VoidSyncManager.markBatteryDirty(this);
	}

	public CompoundTag serializeNBT() {
		CompoundTag nbt = new CompoundTag();
		nbt.putLong("Energy", energy);
		return nbt;
	}

	public void deserializeNBT(CompoundTag nbt) {
		// 配置容量可能小于存档中的旧储能，读档时按当前容量截断
		energy = Math.min(nbt.getInt("Energy"), getMaxEnergyStored());
	}

}
