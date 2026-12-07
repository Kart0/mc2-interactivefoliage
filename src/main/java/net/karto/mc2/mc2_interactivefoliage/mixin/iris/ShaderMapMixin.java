package net.karto.mc2.mc2_interactivefoliage.mixin.iris;

//? >=26.3 {
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.irisshaders.iris.pipeline.programs.ShaderMap;
import net.karto.mc2.mc2_interactivefoliage.gpu.IrisFoliageShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris's pass sets a pipeline by looking the pack's shader up again for it, which would put the pack's own shader back
 * in place of the mod's swaying copy. While the foliage's pipeline is being set, the lookup answers with the copy.
 */
@Mixin(value = ShaderMap.class, remap = false)
public abstract class ShaderMapMixin {

	@Inject(method = "getShader", at = @At("HEAD"), cancellable = true, require = 0)
	private void mc2$foliageShader(ShaderKey key, CallbackInfoReturnable<ExtendedShader> cir) {
		ExtendedShader forced = IrisFoliageShaders.forcedShader();
		if (forced != null) {
			cir.setReturnValue(forced);
		}
	}
}
//?}
