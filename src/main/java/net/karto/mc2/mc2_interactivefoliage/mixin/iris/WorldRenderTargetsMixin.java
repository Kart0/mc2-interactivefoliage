package net.karto.mc2.mc2_interactivefoliage.mixin.iris;

//? >=26.3 {

import net.irisshaders.iris.targets.WorldRenderTargets;
import net.karto.mc2.mc2_interactivefoliage.gpu.IrisFoliageShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Iris 1.12 decides which attachments each program draws to while it builds the pack's programs, and refuses a program
 * registering after the first frame. The mod builds its copies later, and each is built under the name of the pack's
 * program it copies (see IrisFoliageShaders.programName), whose attachments are the ones it draws to, so what a copy
 * would register is already there and is left out.
 */
@Mixin(value = WorldRenderTargets.class, remap = false)
public abstract class WorldRenderTargetsMixin {

	@Inject(method = "register(Ljava/lang/String;[ILjava/util/List;)V", at = @At("HEAD"), cancellable = true)
	private void mc2$skipFoliageRegistration(String name, int[] drawBuffers, List<?> phases, CallbackInfo ci) {
		if (IrisFoliageShaders.isBuilding()) {
			ci.cancel();
		}
	}
}
//?}
