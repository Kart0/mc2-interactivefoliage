package net.karto.mc2.mc2_interactivefoliage.mixin.modelbake;

//? forge {
/*import net.karto.mc2.mc2_interactivefoliage.platform.forge.ForgeFoliageHooks;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/^*
 * Wraps the foliage's models once every mod has had the bake event: once the event is posted, and after ModernFix's
 * dynamic resources, which posts it in its own way, to each mod in turn. See ForgeFoliageHooks.wrapModels.
 ^/
@Mixin(value = ForgeHooksClient.class, remap = false)
public abstract class ModifyBakingResultMixin {

	@Inject(method = "onModifyBakingResult", at = @At("TAIL"))
	private static void mc2$wrapFoliageModels(Map<ResourceLocation, BakedModel> models, ModelBakery bakery,
			CallbackInfo ci) {
		ForgeFoliageHooks.wrapModels(models);
	}
}
*///?} elif neoforge {
/*import net.karto.mc2.mc2_interactivefoliage.platform.neoforge.NeoforgeFoliageHooks;
import net.minecraft.client.resources.model.ModelBakery;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/^*
 * Wraps the foliage's models once every mod has had the bake event: once the event is posted, and after ModernFix's
 * dynamic resources, which before 1.21.11 posts it in its own way, to each mod in turn. See
 * NeoforgeFoliageHooks.wrapModels.
 ^/
@Mixin(value = ClientHooks.class, remap = false)
public abstract class ModifyBakingResultMixin {

	@Inject(method = "onModifyBakingResult", at = @At("TAIL"))
	//? >=26.4 {
	/^// 26.4 hands the hook the material baker and the item atlas's preparations as well.
	private static void mc2$wrapFoliageModels(ModelBakery.BakingResult result,
			net.minecraft.client.resources.model.sprite.MaterialBaker materials,
			net.minecraft.client.renderer.texture.SpriteLoader.Preparations blockSprites,
			net.minecraft.client.renderer.texture.SpriteLoader.Preparations itemSprites, ModelBakery bakery,
			CallbackInfo ci) {
		NeoforgeFoliageHooks.wrapModels(result.blockStateModels());
	}
	^///?} elif >=1.21.11 {
	/^private static void mc2$wrapFoliageModels(ModelBakery.BakingResult result,
			net.minecraft.client.renderer.texture.SpriteLoader.Preparations sprites, ModelBakery bakery, CallbackInfo ci) {
		NeoforgeFoliageHooks.wrapModels(result.blockStateModels());
	}
	^///?} else {
	/^private static void mc2$wrapFoliageModels(
			Map<net.minecraft.client.resources.model.ModelResourceLocation, net.minecraft.client.resources.model.BakedModel> models,
			Map<net.minecraft.resources.ResourceLocation, net.minecraft.client.resources.model.AtlasSet.StitchResult> atlases,
			ModelBakery bakery, CallbackInfo ci) {
		NeoforgeFoliageHooks.wrapModels(models);
	}
	^///?}
}
*///?}
