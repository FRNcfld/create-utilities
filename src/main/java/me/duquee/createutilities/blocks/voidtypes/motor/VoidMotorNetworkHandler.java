package me.duquee.createutilities.blocks.voidtypes.motor;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import me.duquee.createutilities.CreateUtilities;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.levelWrappers.WorldHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

import javax.annotation.Nullable;
import java.util.*;

public class VoidMotorNetworkHandler {

	static final Map<LevelAccessor, Map<NetworkKey, Set<BlockPos>>> connections =
			new IdentityHashMap<>();

	public Set<BlockPos> getNetworkOf(LevelAccessor world, VoidMotorLinkBehaviour actor) {
		return networksIn(world).computeIfAbsent(actor.getNetworkKey(), k -> new LinkedHashSet<>());
	}

	public Map<NetworkKey, Set<BlockPos>> networksIn(LevelAccessor world) {
		Map<NetworkKey, Set<BlockPos>> networks = connections.get(world);
		if (networks == null) {
			networks = new HashMap<>();
			connections.put(world, networks);
		}
		return networks;
	}

	public void onLoadWorld(LevelAccessor world) {
		connections.computeIfAbsent(world, w -> new HashMap<>());
		Create.LOGGER.debug("Prepared Void Motor Network Space for " + WorldHelper.getDimensionID(world));
	}

	public void onUnloadWorld(LevelAccessor world) {
		connections.remove(world);
		Create.LOGGER.debug("Removed Void Motor Network Space for " + WorldHelper.getDimensionID(world));
	}

	public void addToNetwork(LevelAccessor world, VoidMotorLinkBehaviour actor) {
		getNetworkOf(world, actor).add(actor.getPos());
		if (actor.blockEntity instanceof VoidMotorTileEntity voidMotor) voidMotor.onConnectToVoidNetwork();
	}

	public void removeFromNetwork(LevelAccessor world, VoidMotorLinkBehaviour actor) {
		if (actor.blockEntity instanceof VoidMotorTileEntity voidMotor) voidMotor.onDisconnectFromVoidNetwork();
		Map<NetworkKey, Set<BlockPos>> networksInWorld = networksIn(world);
		NetworkKey key = actor.getNetworkKey();
		Set<BlockPos> network = networksInWorld.get(key);
		if (network == null) return;
		network.remove(actor.getPos());
		if (network.isEmpty()) networksInWorld.remove(key);
	}

	public static class NetworkKey {

		@Nullable
		public final GameProfile owner;
		public final Couple<Frequency> frequencies;
		private final int hash;

		public NetworkKey(@Nullable GameProfile owner, Frequency frequencyFirst, Frequency frequencySecond) {
			this.owner = owner;
			this.frequencies = Couple.create(frequencyFirst, frequencySecond);
			int ownerHash = owner == null ? 0 : owner.getId() != null ? owner.getId().hashCode() : owner.hashCode();
			this.hash = 31 * ownerHash + frequencies.hashCode();
		}

		public void writeToBuffer(FriendlyByteBuf buffer) {
			buffer.writeItem(frequencies.get(true).getStack());
			buffer.writeItem(frequencies.get(false).getStack());
			buffer.writeBoolean(owner != null);
			if (owner != null) buffer.writeGameProfile(owner);
		}

		public static NetworkKey fromBuffer(FriendlyByteBuf buffer) {
			ItemStack frequencyFirst = buffer.readItem();
			ItemStack frequencyLast = buffer.readItem();
			GameProfile owner = null;
			if (buffer.readBoolean()) owner = buffer.readGameProfile();
			return new NetworkKey(owner, Frequency.of(frequencyFirst), Frequency.of(frequencyLast));
		}

		@Override
		public int hashCode() {
			return hash;
		}

		@Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (obj == null || getClass() != obj.getClass())
				return false;
			NetworkKey other = (NetworkKey) obj;
			return sameOwner(owner, other.owner) && frequencies.equals(other.frequencies);
		}

		private static boolean sameOwner(@Nullable GameProfile a, @Nullable GameProfile b) {
			if (a == b) return true;
			if (a == null || b == null) return false;
			if (a.getId() != null && b.getId() != null) return a.getId().equals(b.getId());
			return Objects.equals(a, b);
		}

		public CompoundTag serialize() {
			CompoundTag tag = new CompoundTag();
			if (owner != null) {
				CompoundTag tag_ = new CompoundTag();
				NbtUtils.writeGameProfile(tag_, owner);
				tag.put("Owner", tag_);
			}
			tag.put("FrequencyFirst", frequencies.get(true).getStack().save(new CompoundTag()));
			tag.put("FrequencyLast", frequencies.get(false).getStack().save(new CompoundTag()));
			return tag;
		}

		public static NetworkKey deserialize(CompoundTag tag) {
			Frequency frequencyFirst = Frequency.of(ItemStack.of(tag.getCompound("FrequencyFirst")));
			Frequency frequencyLast = Frequency.of(ItemStack.of(tag.getCompound("FrequencyLast")));
			GameProfile owner = tag.contains("Owner", 10) ? NbtUtils.readGameProfile(tag.getCompound("Owner")) : null;
			return new NetworkKey(owner, frequencyFirst, frequencyLast);
		}

		@Override
		public String toString() {
			return serialize().toString();
		}

		public static NetworkKey fromString(String json) {

			CompoundTag tag;
			try {
				tag = TagParser.parseTag(json);
			} catch (CommandSyntaxException e) {
				CreateUtilities.LOGGER.error("Tried to load invalid NetworkKey '" + json + "'");
				return null;
			}

			return deserialize(tag);
		}

	}

}
