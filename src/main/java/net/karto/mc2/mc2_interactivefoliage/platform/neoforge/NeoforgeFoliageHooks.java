package net.karto.mc2.mc2_interactivefoliage.platform.neoforge;

//? neoforge && >=1.21.1 {

/*import com.github.razorplay01.sway.api.SwayAPI;
import com.github.razorplay01.sway.platform.neoforge.util.SwayModel;
import net.karto.mc2.mc2_interactivefoliage.ModTemplate;
import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageRenderer;
import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageSplit;
import net.minecraft.client.multiplayer.ClientLevel;
//? >=26.1.2 {
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
//?} elif >=1.21.11 {
/^import net.minecraft.client.renderer.block.model.BlockStateModel;
^///?} else {
/^import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import java.io.IOException;
^///?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
//? >=26.3 {
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
//?}
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.lang.reflect.Field;
import java.util.Map;

/^*
 * Where the GPU foliage renderer meets NeoForge: the model wrapper, the draw, and chunks coming and going.
 ^/
@EventBusSubscriber(modid = ModTemplate.MOD_ID, value = Dist.CLIENT)
public final class NeoforgeFoliageHooks {

	private NeoforgeFoliageHooks() {
	}

	//? >=26.3 {
	// From 26.3 the opaque world is drawn inside one pass vanilla opens itself, and AfterOpaqueBlocks fires inside it,
	// where no buffer may be written. The frame is prepared as the level's extraction ends instead -- as Fabric's
	// END_EXTRACTION does -- and drawn into vanilla's pass by LevelPassMixin.
	@SubscribeEvent
	public static void onExtractLevelRenderState(ExtractLevelRenderStateEvent event) {
		GpuFoliageRenderer.draw(event.getRenderState());
	}
	//?} elif >=1.21.11 {
	/^@SubscribeEvent
	public static void onRenderLevelStage(RenderLevelStageEvent.AfterOpaqueBlocks event) {
		GpuFoliageRenderer.draw(event.getLevelRenderState());
	}
	^///?} else {
	/^// Straight after the cutout terrain, the last of the opaque layers. Sodium fires the same stage as it
	// draws its own layers. The camera, the frustum and the terrain's matrices come with it.
	@SubscribeEvent
	public static void onRenderLevelStage(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			GpuFoliageRenderer.draw(event.getCamera().getPosition(), event.getFrustum(),
					event.getModelViewMatrix(), event.getProjectionMatrix());
		}
	}
	^///?}

	@SubscribeEvent
	public static void onChunkLoad(ChunkEvent.Load event) {
		// Loaded client chunks are always full ones, though before 1.21.11 the event only promises a ChunkAccess.
		if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk) {
			GpuFoliageRenderer.discoverChunk(level, chunk);
		}
	}

	@SubscribeEvent
	public static void onChunkUnload(ChunkEvent.Unload event) {
		if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk) {
			GpuFoliageRenderer.forgetChunk(level, chunk);
		}
	}

	//? >=1.21.11 {
	/^*
	 * Wraps the foliage's models, and hands back the ones Sway wraps but only pushes. Called once every mod has had the
	 * bake event (see ModifyBakingResultMixin): this wrapper goes inside Sway's -- Sway deforms in collectParts too, so
	 * the renderer meshes through this one for plain geometry -- and Sway's wrapper is only there to hand back once Sway
	 * has had the event. The mods' handlers run in no order to rely on, so neither is left to them.
	 * <p>
	 * Each model is asked for by its block state, never by walking the map: with ModernFix's dynamic resources asking
	 * for a model bakes it, and walking the map baked every model in the game at startup.
	 ^/
	public static void wrapModels(Map<BlockState, BlockStateModel> models) {
		for (Block block : BuiltInRegistries.BLOCK) {
			boolean waves = GpuFoliageSplit.mayWave(block);
			// Sway wraps the model of every block it knows, the ones it only pushes and never bends as well: Snow! Real
			// Magic's snow, whose plant inside bends on its own. Its wrapper answers through its parts, so the snow's own
			// drawing -- the snow and the plant in it, through Fabric's rendering API -- is skipped and only the snow is
			// drawn. Those models are handed back as they were.
			boolean pushedOnly = !waves && SwayAPI.isInteractive(block) && !GpuFoliageSplit.bends(block);
			if (!waves && !pushedOnly) {
				continue;
			}
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				BlockStateModel model = models.get(state);
				if (model == null) {
					continue;
				}
				if (pushedOnly) {
					if (model instanceof SwayModel sway) {
						BlockStateModel inside = insideSway(sway);
						if (inside != null) {
							models.put(state, inside);
						}
					}
					continue;
				}
				if (model instanceof SwayModel sway) {
					BlockStateModel inside = insideSway(sway);
					// A wrapper Sway shares between states is opened once.
					if (inside instanceof NeoforgeFoliageModel wrapped) {
						GpuFoliageSplit.registerGpuModel(state, wrapped);
						continue;
					}
					if (inside != null) {
						NeoforgeFoliageModel wrapped = new NeoforgeFoliageModel(inside);
						if (putInsideSway(sway, wrapped)) {
							GpuFoliageSplit.registerGpuModel(state, wrapped);
							continue;
						}
					}
				}
				// A block Sway does not wrap, or a wrapper that could not be opened: this one goes around it.
				NeoforgeFoliageModel wrapped = new NeoforgeFoliageModel(model);
				GpuFoliageSplit.registerGpuModel(state, wrapped);
				models.put(state, wrapped);
			}
		}
	}

	private static Field swayParent;
	private static boolean swayParentMissing;

	/^* The model Sway wrapped, or null if its wrapper is not one this knows. ^/
	private static BlockStateModel insideSway(SwayModel sway) {
		Field parent = swayParent();
		if (parent == null) {
			return null;
		}
		try {
			return (BlockStateModel) parent.get(sway);
		} catch (ReflectiveOperationException | RuntimeException e) {
			swayParentMissing = true;
			ModTemplate.LOGGER.warn("Could not open Sway's model wrapper", e);
			return null;
		}
	}

	/^* Puts a model in place of the one Sway wrapped; false if its wrapper could not be opened. ^/
	private static boolean putInsideSway(SwayModel sway, BlockStateModel model) {
		Field parent = swayParent();
		if (parent == null) {
			return false;
		}
		try {
			parent.set(sway, model);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			swayParentMissing = true;
			ModTemplate.LOGGER.warn("Could not open Sway's model wrapper", e);
			return false;
		}
	}

	private static Field swayParent() {
		if (swayParentMissing) {
			return null;
		}
		if (swayParent == null) {
			try {
				swayParent = SwayModel.class.getDeclaredField("parent");
				swayParent.setAccessible(true);
			} catch (ReflectiveOperationException | RuntimeException e) {
				swayParentMissing = true;
				ModTemplate.LOGGER.warn("Could not open Sway's model wrapper", e);
				return null;
			}
		}
		return swayParent;
	}
	//?} else {
	/^// Wraps the foliage's models, and hands back the ones Sway wraps but only pushes. Called once every mod has had the
	// bake event (see ModifyBakingResultMixin), since this wrapper has to go around Sway's -- see NeoforgeFoliageModel --
	// and the mods' handlers run in no order to rely on: ModernFix's dynamic resources hands the event to the mods in the
	// order of a hash map. Plants were drawn twice wherever Sway's wrapper went around this one.
	// Each model is asked for by its id, never by walking the map: with dynamic resources asking for a model bakes it,
	// and walking the map baked every model in the game at startup.
	public static void wrapModels(Map<ModelResourceLocation, BakedModel> models) {
		for (Block block : BuiltInRegistries.BLOCK) {
			boolean waves = GpuFoliageSplit.mayWave(block);
			// Sway wraps the model of every block it knows, the ones it only pushes and never bends as well: Snow! Real
			// Magic's snow, whose plant inside bends on its own. Its wrapper says the model is a plain one, so the snow's
			// own drawing -- the snow and the plant in it -- is skipped and only the snow is drawn. Those models are
			// handed back as they were.
			boolean pushedOnly = !waves && SwayAPI.isInteractive(block) && !GpuFoliageSplit.bends(block);
			if (!waves && !pushedOnly) {
				continue;
			}
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				ModelResourceLocation id = BlockModelShaper.stateToModelLocation(state);
				BakedModel model = models.get(id);
				if (model == null) {
					continue;
				}
				if (waves) {
					// The renderer looks models up by block state, and meshes from the model as the other mods left it.
					GpuFoliageSplit.registerGpuModel(state, model);
					models.put(id, new NeoforgeFoliageModel(model));
				} else if (model instanceof SwayModel sway) {
					BakedModel inside = insideSway(sway);
					if (inside != null) {
						models.put(id, inside);
					}
				}
			}
		}
	}

	private static Field swayParent;
	private static boolean swayParentMissing;

	// The model Sway wrapped, or null if its wrapper is not one this knows.
	private static BakedModel insideSway(SwayModel sway) {
		if (swayParentMissing) {
			return null;
		}
		try {
			if (swayParent == null) {
				swayParent = SwayModel.class.getDeclaredField("parent");
				swayParent.setAccessible(true);
			}
			return (BakedModel) swayParent.get(sway);
		} catch (ReflectiveOperationException | RuntimeException e) {
			swayParentMissing = true;
			ModTemplate.LOGGER.warn("Could not unwrap Sway's model of a block it only pushes; Snow! Real Magic's snow "
					+ "may not be drawn", e);
			return null;
		}
	}

	// The foliage shader is loaded with the game's own core shaders, and again on every resource reload.
	@SubscribeEvent
	public static void registerShaders(RegisterShadersEvent event) throws IOException {
		event.registerShader(
				new ShaderInstance(event.getResourceProvider(),
						ResourceLocation.fromNamespaceAndPath(ModTemplate.MOD_ID, "foliage_legacy"),
						GpuFoliageRenderer.legacyVertexFormat()),
				GpuFoliageRenderer::onLegacyShaderLoaded);
	}
	^///?}
}
*///?}
