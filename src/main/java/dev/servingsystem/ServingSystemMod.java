package dev.servingsystem;

import dev.servingsystem.block.FriedRiceBowlBlock;
import dev.servingsystem.item.ServingPlacementHandler;
import dev.servingsystem.tray.Trays;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ServingSystemMod implements ModInitializer {
	public static final String MOD_ID = "serving_system";
	public static final ResourceKey<Block> FRIED_RICE_BOWL_KEY = ResourceKey.create(Registries.BLOCK, id("fried_rice_bowl"));
	public static final FriedRiceBowlBlock FRIED_RICE_BOWL = new FriedRiceBowlBlock(
		BlockBehaviour.Properties.of()
			.forceSolidOn()
			.noOcclusion()
			.strength(0.5F)
			.mapColor(MapColor.WOOD)
			.sound(BlockSoundSets.WOOD)
			.pushReaction(PushReaction.POPPED)
			.setId(FRIED_RICE_BOWL_KEY)
	);

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.BLOCK, FRIED_RICE_BOWL_KEY, FRIED_RICE_BOWL);
		Trays.register();
		UseBlockCallback.EVENT.register(ServingPlacementHandler::onUseBlock);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
