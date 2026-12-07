package net.karto.mc2.mc2_interactivefoliage.mixin.polytone;

//? >=1.21.1 && <26.3 {
/*import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/^*
 * Draws the GPU foliage into the shadow map of Polytone Shadows, the addon real-time shadows moved to once Polytone
 * dropped them (1.21.1 from 5.3.0, 26.1.2 from 6.9.0, 26.2 from 6.10.0). Its ShadowCasterRenderer draws the terrain
 * and the block entities, takes a copy of the depth when the map is to be reused for a few frames, and draws the
 * entities over it; on the frames between it puts the copy back and draws the entities again, relative to the camera
 * the map was drawn for. The foliage moves as entities do, so it goes in with them, after the copy: as the depth clamp
 * is turned off at the end of either method. Its sway then shows every frame, reused map or not.
 * <p>
 * The addon is not compiled against: its classes are named, and the map is read through its accessors by name. Where
 * the addon is missing or written otherwise, nothing here applies.
 ^/
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polyshadows.ShadowCasterRenderer", remap = false)
public abstract class PolyShadowsCasterMixin {

	private static MethodHandle mc2$shadowMatrix;
	private static MethodHandle mc2$lightView;
	private static MethodHandle mc2$lightProj;
	private static MethodHandle mc2$renderedCamPos;
	//? >=1.21.11 {
	private static MethodHandle mc2$color;
	private static MethodHandle mc2$depth;
	//?}
	private static boolean mc2$failed;

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDisable(I)V", ordinal = 0),
			require = 0)
	//? >=26.1.2 {
	private static void mc2$drawFoliageShadow(Minecraft minecraft, ClientLevel level, Camera camera, float partialTick,
			@Coerce Object map, @Coerce Object settings, Matrix4f cameraViewProjection,
			com.mojang.blaze3d.buffers.GpuBufferSlice fog, CallbackInfo ci) {
	//?} else {
	/^// 1.21.1's addon is not out yet: written after the Polytone release it comes from, with no fog slice.
	private static void mc2$drawFoliageShadow(Minecraft minecraft, ClientLevel level, Camera camera, float partialTick,
			@Coerce Object map, @Coerce Object settings, Matrix4f cameraViewProjection, CallbackInfo ci) {
	^///?}
		mc2$draw(map, false);
	}

	@Inject(method = "redrawEntitiesOnReusedMap", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDisable(I)V",
			ordinal = 0), require = 0)
	//? >=26.1.2 {
	private static void mc2$redrawFoliageShadow(Minecraft minecraft, ClientLevel level, @Coerce Object map,
			@Coerce Object settings, com.mojang.blaze3d.buffers.GpuBufferSlice fog, Matrix4f cameraViewProjection,
			Vec3 liveCamera, CallbackInfo ci) {
	//?} else {
	/^private static void mc2$redrawFoliageShadow(Minecraft minecraft, ClientLevel level, @Coerce Object map,
			@Coerce Object settings, Matrix4f cameraViewProjection, Vec3 liveCamera, CallbackInfo ci) {
	^///?}
		mc2$draw(map, true);
	}

	/^*
	 * Drawn from the camera with the map's matrix as the map is drawn; as the entities are on a reused map, relative to
	 * where it was drawn from with the light's matrices it was drawn with, which the map keeps until it is drawn again.
	 ^/
	private static void mc2$draw(Object map, boolean reused) {
		if (mc2$failed) {
			return;
		}
		try {
			if (mc2$shadowMatrix == null) {
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				Class<?> type = map.getClass();
				mc2$shadowMatrix = lookup.findVirtual(type, "shadowMatrix", MethodType.methodType(Matrix4f.class));
				mc2$lightView = lookup.findVirtual(type, "lightView", MethodType.methodType(Matrix4f.class));
				mc2$lightProj = lookup.findVirtual(type, "lightProj", MethodType.methodType(Matrix4f.class));
				mc2$renderedCamPos = lookup.findVirtual(type, "renderedCamPos", MethodType.methodType(Vec3.class));
				//? >=1.21.11 {
				mc2$color = lookup.findVirtual(type, "colorTextureView",
						MethodType.methodType(com.mojang.blaze3d.textures.GpuTextureView.class));
				mc2$depth = lookup.findVirtual(type, "depthTextureView",
						MethodType.methodType(com.mojang.blaze3d.textures.GpuTextureView.class));
				//?}
			}
			Vec3 from = null;
			Matrix4f matrix;
			if (reused) {
				from = (Vec3) mc2$renderedCamPos.invoke(map);
				matrix = new Matrix4f((Matrix4f) mc2$lightProj.invoke(map)).mul((Matrix4f) mc2$lightView.invoke(map));
			} else {
				matrix = (Matrix4f) mc2$shadowMatrix.invoke(map);
			}
			//? >=1.21.11 {
			GpuFoliageRenderer.drawPolytoneShadow(from, matrix,
					(com.mojang.blaze3d.textures.GpuTextureView) mc2$color.invoke(map),
					(com.mojang.blaze3d.textures.GpuTextureView) mc2$depth.invoke(map));
			//?} else {
			/^GpuFoliageRenderer.drawPolytoneShadow(from, matrix);
			^///?}
		} catch (Throwable e) {
			// An addon whose shadow map reads otherwise: its shadows go without the foliage, the game goes on.
			mc2$failed = true;
			net.karto.mc2.mc2_interactivefoliage.ModTemplate.LOGGER.warn(
					"Polytone Shadows' shadow map could not be read; the GPU foliage casts no shadow into it", e);
		}
	}
}
*///?}
