package me.duquee.createutilities.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CUConfig {

	public static final ForgeConfigSpec SPEC;

	public static final ForgeConfigSpec.IntValue VOID_BATTERY_CAPACITY;
	public static final ForgeConfigSpec.IntValue VOID_BATTERY_TRANSFER_SPEED;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

		builder.comment("Void Battery settings").push("void_battery");

		VOID_BATTERY_CAPACITY = builder
				.comment("Maximum energy stored per Void Battery network, in FE.")
				.defineInRange("capacity", 6400000, 1, Integer.MAX_VALUE);

		VOID_BATTERY_TRANSFER_SPEED = builder
				.comment("Maximum energy received or extracted per tick by a Void Battery network, in FE/t.")
				.defineInRange("transferSpeed", 640000, 1, Integer.MAX_VALUE);

		builder.pop();
		SPEC = builder.build();
	}

	private CUConfig() {
	}

	public static int voidBatteryCapacity() {
		return VOID_BATTERY_CAPACITY.get();
	}

	public static int voidBatteryTransferSpeed() {
		return VOID_BATTERY_TRANSFER_SPEED.get();
	}

}
