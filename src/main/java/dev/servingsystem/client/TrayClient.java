package dev.servingsystem.client;

import dev.servingsystem.tray.TrayBlock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;

public final class TrayClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register(
			ModelModifier.WRAP_PHASE, (model, context) ->
				context.state().getBlock() instanceof TrayBlock ? new TrayModel(model) : model));
	}
}
