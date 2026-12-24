package me.duquee.createutilities.blocks.voidtypes.tank;

import com.simibubi.create.infrastructure.config.AllConfigs;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import me.duquee.createutilities.networking.VoidSyncManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

public class VoidTank extends FluidTank {

	public static int capacity() {
		return AllConfigs.server().fluids.fluidTankCapacity.get() * 1000;
	}

	private final NetworkKey key;

	@Nullable
	private ResourceKey<Level> lastDimension;
	private boolean loading;

	public VoidTank(NetworkKey key) {
		super(capacity());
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

	@Override
	public FluidTank readFromNBT(CompoundTag nbt) {
		// FluidTank.readFromNBT 会回调 onContentsChanged，读档时不应触发同步或标脏
		loading = true;
		try {
			return super.readFromNBT(nbt);
		} finally {
			loading = false;
		}
	}

	@Override
	protected void onContentsChanged() {
		if (loading) return;
		if (CreateUtilities.VOID_TANKS_DATA != null) CreateUtilities.VOID_TANKS_DATA.setDirty();
		VoidSyncManager.markTankDirty(this);
	}

}
