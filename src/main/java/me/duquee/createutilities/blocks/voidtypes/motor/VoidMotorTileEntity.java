package me.duquee.createutilities.blocks.voidtypes.motor;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.tuple.Triple;

import java.util.List;
import java.util.Set;

public class VoidMotorTileEntity extends KineticBlockEntity {

	VoidMotorLinkBehaviour link;

	public VoidMotorTileEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
		super(typeIn, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		createLink();
		behaviours.add(link);
	}

	public void createLink() {

		Triple<VoidLinkSlot, VoidLinkSlot, VoidLinkSlot> slots = VoidLinkSlot.makeSlots(
				index -> new VoidLinkSlot(index,
						state -> state.getValue(VoidMotorBlock.FACING),
						VecHelper.voxelSpace(5.5F, 10.5F, -.001F)));

		link = new VoidMotorLinkBehaviour(this, slots);

	}

	public void onConnectToVoidNetwork() {
		attachKinetics();
	}

	public void onDisconnectFromVoidNetwork() {
		detachKinetics();
		removeSource();
	}

	@Override
	public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
		// 以网络中坐标最小的马达为 hub 组成星形拓扑，避免 N 个马达两两相连产生 N² 条传播边；
		// 网络只包含已加载的马达，hub 必然存在。
		Set<BlockPos> network = link.getNetwork();
		if (network.size() <= 1) return neighbours;
		BlockPos self = getBlockPos();
		BlockPos hub = null;
		for (BlockPos pos : network) {
			if (hub == null || pos.asLong() < hub.asLong()) hub = pos;
		}
		if (hub == null) return neighbours;
		if (hub.equals(self)) neighbours.addAll(network);
		else neighbours.add(hub);
		return neighbours;
	}

	@Override
	public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
		VoidMotorLinkBehaviour targetLink = (VoidMotorLinkBehaviour) BlockEntityBehaviour.get(target, VoidMotorLinkBehaviour.TYPE);
		if (targetLink != null) return targetLink.getNetworkKey().equals(link.getNetworkKey()) ? 1 : 0;
		return 0;
	}

	@Override
	protected boolean isNoisy() {
		return false;
	}

}
