package net.karto.mc2.mc2_interactivefoliage.mixin;

//? >=1.20.1 {

import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageRenderer;
//? >=26.2 {
import net.minecraft.client.renderer.extract.LevelExtractor;
//?} else {
/*import net.minecraft.client.renderer.LevelRenderer;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? >=1.21.11 && <26.1.2 {
/*import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Keeps the mod's foliage geometry in step with the light and models it was built from.
 * <p>
 * The class that marks sections dirty moved in 26.2: it was {@code LevelRenderer} and became
 * {@code LevelExtractor}. Both carry the same two methods, so only the target changes.
 * <p>
 * Sodium overwrites the vanilla routes that mark a section dirty for a block change, so those are
 * followed elsewhere ({@code ClientLevelMixin}, and chunk loads through Fabric's chunk events). What
 * still reaches the public {@code setSectionDirty} is light arriving or changing, which foliage bakes
 * into its vertices. {@code allChanged} covers the wholesale cases: a resource pack reload, a world
 * swap, or a video option such as smooth lighting.
 */
//? >=26.2 {
@Mixin(LevelExtractor.class)
//?} else {
/*@Mixin(LevelRenderer.class)
*///?}
public abstract class LevelExtractorMixin {

	@Inject(method = "setSectionDirty(III)V", at = @At("TAIL"))
	private void mc2$foliageLightChanged(int sectionX, int sectionY, int sectionZ, CallbackInfo ci) {
		GpuFoliageRenderer.onLightChanged(sectionX, sectionY, sectionZ);
	}

	/**
	 * The private method every one of those routes ends in. A mod may call it itself: LambDynamicLights does before 26.2,
	 * through an accessor, for the sections around a light on the move, and those never pass through the public one. A
	 * section asked for here is rebuilt in its turn; one whose light changed is hurried by the method above, which runs
	 * after this.
	 */
	@Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), require = 0)
	private void mc2$foliageSectionAsked(int sectionX, int sectionY, int sectionZ, boolean onMainThread, CallbackInfo ci) {
		GpuFoliageRenderer.onSectionAsked(sectionX, sectionY, sectionZ);
	}

	/** Whether the box being asked for is a block change the level reports, which ClientLevelMixin follows already. */
	@Unique
	private boolean mc2$blockChanging;

	@Inject(method = "setBlockDirty(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V",
			at = @At("HEAD"))
	private void mc2$foliageBlockChanging(CallbackInfo ci) {
		mc2$blockChanging = true;
	}

	@Inject(method = "setBlockDirty(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V",
			at = @At("RETURN"))
	private void mc2$foliageBlockChanged(CallbackInfo ci) {
		mc2$blockChanging = false;
	}

	/**
	 * A box of blocks asked for at once by another mod, which Sodium takes over before it reaches the method above. A
	 * block change asks this way too, and is left out: it rebuilds the sections it touches already, and in a hurry.
	 */
	@Inject(method = "setBlocksDirty(IIIIII)V", at = @At("HEAD"))
	private void mc2$foliageBlocksAsked(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, CallbackInfo ci) {
		if (!mc2$blockChanging) {
			GpuFoliageRenderer.onBlocksAsked(minX, minY, minZ, maxX, maxY, maxZ);
		}
	}

	@Inject(method = "allChanged", at = @At("TAIL"))
	private void mc2$foliageAllChanged(CallbackInfo ci) {
		GpuFoliageRenderer.discardAll();
	}

	//? >=1.21.11 && <26.1.2 {
	/*/^*
	 * From 26.1.2 on the camera render state carries the cull frustum, and the renderer reads it there.
	 * Before that nothing hands it out, so it is caught here as vanilla prepares it -- on the frame path
	 * itself, which Sodium leaves in place, rather than on the terrain culling it replaces. On 1.21.1 it
	 * returns nothing, and Fabric's render event hands the frustum over instead.
	 ^/
	@Inject(method = "prepareCullFrustum", at = @At("RETURN"))
	private void mc2$foliageCullFrustum(CallbackInfoReturnable<Frustum> cir) {
		GpuFoliageRenderer.onCullFrustum(cir.getReturnValue());
	}
	*///?}
}
//?}
