package dev.servingsystem.tray;

import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class TrayEntity extends BlockEntity implements RenderDataBlockEntity {
	private int contents;

	public TrayEntity(BlockPos pos, BlockState state) {
		super(Trays.TYPE, pos, state);
	}

	public void update(int data) {
		contents = data;
		setChanged();
		if (level instanceof ServerLevel server) server.getChunkSource().blockChanged(getBlockPos());
	}

	@Override
	public Integer getRenderData() {
		return contents;
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(Trays.KEY, contents);
	}

	@Override
	public void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		contents = input.getIntOr(Trays.KEY, 0);
		if (level != null && level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
