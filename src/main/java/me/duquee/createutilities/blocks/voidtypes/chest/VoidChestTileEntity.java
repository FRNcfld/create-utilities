package me.duquee.createutilities.blocks.voidtypes.chest;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VoidChestTileEntity extends SmartBlockEntity implements MenuProvider {

	VoidLinkBehaviour link;
	VoidChestInventory inventory;

	private int openCount;
	public LerpedFloat lid = LerpedFloat.linear().startWithValue(0);

	// 稳定的能力包装：内部动态解析当前 NetworkKey 对应的库存，
	// 修改频率/所有者后已连接管道持有的引用仍会操作新网络。
	private final IItemHandler itemHandler = new IItemHandler() {
		@Override
		public int getSlots() {
			return getItemStorage().getSlots();
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return getItemStorage().getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return getItemStorage().insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return getItemStorage().extractItem(slot, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return getItemStorage().getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return getItemStorage().isItemValid(slot, stack);
		}
	};
	private final LazyOptional<IItemHandler> itemHandlerCapability = LazyOptional.of(() -> itemHandler);

	public VoidChestTileEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public void createLink() {

		Triple<VoidLinkSlot, VoidLinkSlot, VoidLinkSlot> slots = VoidLinkSlot.makeSlots(
				index -> new VoidLinkSlot(index,
						state -> state.getValue(VoidChestBlock.FACING),
						VecHelper.voxelSpace(5.5F, 7.5F, .999F)) );

		link = new VoidLinkBehaviour(this, slots);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		createLink();
		behaviours.add(link);
	}

	private boolean hasPersistentStorageData() {
		return level != null && !level.isClientSide && getPersistentStorageData() != null;
	}

	private static VoidChestInventoriesData getPersistentStorageData() {
		return CreateUtilities.VOID_CHEST_INVENTORIES_DATA;
	}

	public VoidChestInventory getItemStorage() {
		if (hasPersistentStorageData())
			return getPersistentStorageData().computeStorageIfAbsent(link.getNetworkKey());
		if (inventory == null) inventory = new VoidChestInventory(link.getNetworkKey());
		return inventory;
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			return itemHandlerCapability.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		itemHandlerCapability.invalidate();
	}

	public boolean isOwner(Player player) {
		return link == null || link.isOwner(player);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		// 先让 behaviour 读出最新的频率/所有者，再构造/更新客户端库存
		super.read(tag, clientPacket);
		if (clientPacket) {
			if (inventory == null) inventory = new VoidChestInventory(link.getNetworkKey());
			else inventory.setKey(link.getNetworkKey());
			inventory.deserializeNBT(tag.getCompound("Inventory"));
			openCount = tag.getInt("OpenCount");
		}
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		// 库存已保存在 VoidChestInventoriesData 中，服务端存档无需重复写入；
		// 客户端只需要同步用于显示/菜单的数据。
		if (clientPacket) {
			tag.put("Inventory", getItemStorage().serializeNBT());
			tag.putInt("OpenCount", openCount);
		}
		super.write(tag, clientPacket);
	}

	@Override
	public @NotNull Component getDisplayName() {
		return Component.translatable("block.createutilities.void_chest");
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return VoidChestContainer.create(id, inventory, this);
	}

	@Override
	public void tick() {
		if (level == null || !level.isClientSide) return;
		lid.chase(openCount > 0 ? 1 : 0, 0.1f, LerpedFloat.Chaser.LINEAR);
		lid.tickChaser();
	}

	public boolean isClosed() {
		return lid.settled() && lid.getChaseTarget() == 0;
	}

	public void startOpen(Player player) {
		if (this.openCount < 0) this.openCount = 0;

		this.openCount++;
		if (level != null) sendData();

		if (this.openCount == 1 && level != null) {
			this.level.gameEvent(player, GameEvent.CONTAINER_OPEN, this.worldPosition);
			this.level.playSound(null, this.worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, this.level.random.nextFloat() * 0.1F + 0.9F);
		}

	}

	public void stopOpen(Player player) {
		this.openCount = Math.max(0, this.openCount - 1);
		if (level != null) sendData();

		if (this.openCount == 0 && level != null) {
			this.level.gameEvent(player, GameEvent.CONTAINER_CLOSE, this.worldPosition);
			this.level.playSound(null, this.worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, this.level.random.nextFloat() * 0.1F + 0.9F);
		}
	}

}
