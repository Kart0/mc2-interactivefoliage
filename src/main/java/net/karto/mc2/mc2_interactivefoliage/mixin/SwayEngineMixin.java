package net.karto.mc2.mc2_interactivefoliage.mixin;

//? >=1.20.1 {

import com.github.razorplay01.sway.client.SwayEngine;
import net.karto.mc2.mc2_interactivefoliage.FoliageBlacklist;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps entities from pushing the blocks the player's blacklist says nothing pushes. Sway reads the block at each
 * position around an entity before anything else; a blacklisted one reads as air there, which Sway leaves alone. Only
 * that read changes: the block, the world and Sway's own lists stay as they are, so it applies at once, alike on the
 * GPU and in the chunk mesh.
 */
@Mixin(SwayEngine.class)
public abstract class SwayEngineMixin {

	// Sway's own method is never renamed, only Minecraft's: the call it makes is the one part looked up in the mappings.
	@Redirect(method = "processBlock", remap = false, at = @At(value = "INVOKE", remap = true, ordinal = 0,
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private static BlockState mc2$blacklistedUnpushed(ClientLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return FoliageBlacklist.unpushed(state) ? Blocks.AIR.defaultBlockState() : state;
	}
}
//?}
