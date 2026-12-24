package me.duquee.createutilities.networking;

import com.simibubi.create.foundation.networking.SimplePacketBase;
import me.duquee.createutilities.blocks.voidtypes.battery.VoidBattery;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import me.duquee.createutilities.blocks.voidtypes.tank.VoidTank;
import me.duquee.createutilities.networking.packets.VoidBatteryUpdatePacket;
import me.duquee.createutilities.networking.packets.VoidTankUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端同步节流：同一网络在一段时间内的多次变化合并为每 SYNC_INTERVAL tick 一次，
 * 并且只发送给变化发生所在维度的玩家，而不是全服所有维度广播。
 */
public final class VoidSyncManager {

	private static final int SYNC_INTERVAL = 5;

	private static int timer = 0;
	private static final Map<NetworkKey, VoidTank> DIRTY_TANKS = new HashMap<>();
	private static final Map<NetworkKey, VoidBattery> DIRTY_BATTERIES = new HashMap<>();

	private VoidSyncManager() {
	}

	public static void markTankDirty(VoidTank tank) {
		DIRTY_TANKS.put(tank.getKey(), tank);
	}

	public static void markBatteryDirty(VoidBattery battery) {
		DIRTY_BATTERIES.put(battery.getKey(), battery);
	}

	public static void tick(@Nullable MinecraftServer server) {
		if (server == null || CUPackets.channel == null) return;
		if (++timer < SYNC_INTERVAL) return;
		timer = 0;

		if (!DIRTY_TANKS.isEmpty()) {
			Map<NetworkKey, VoidTank> tanks = new HashMap<>(DIRTY_TANKS);
			DIRTY_TANKS.clear();
			tanks.forEach((key, tank) -> send(server, tank.getLastDimension(), new VoidTankUpdatePacket(key, tank)));
		}

		if (!DIRTY_BATTERIES.isEmpty()) {
			Map<NetworkKey, VoidBattery> batteries = new HashMap<>(DIRTY_BATTERIES);
			DIRTY_BATTERIES.clear();
			batteries.forEach((key, battery) -> send(server, battery.getLastDimension(), new VoidBatteryUpdatePacket(key, battery)));
		}
	}

	private static void send(MinecraftServer server, @Nullable ResourceKey<Level> dimension, SimplePacketBase packet) {
		if (dimension == null) {
			CUPackets.channel.send(PacketDistributor.ALL.noArg(), packet);
			return;
		}
		ServerLevel level = server.getLevel(dimension);
		if (level == null) {
			CUPackets.channel.send(PacketDistributor.ALL.noArg(), packet);
			return;
		}
		for (ServerPlayer player : level.players()) {
			CUPackets.channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
		}
	}

}
