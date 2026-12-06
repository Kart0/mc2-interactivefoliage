package net.karto.mc2.mc2_interactivefoliage.platform.forge;

//? forge {

/*import com.github.razorplay01.sway.api.SwayAPI;
import com.github.razorplay01.sway.platform.forge.util.SwayModel;
import net.karto.mc2.mc2_interactivefoliage.ModTemplate;
import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageRenderer;
import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageSplit;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.util.Map;

/^* Where the GPU foliage renderer meets Forge: the model wrapper, the shader, the draw, and chunks coming and going. ^/
public final class ForgeFoliageHooks {

	private ForgeFoliageHooks() {
	}

	/^*
	 * Client only. The shader event is the mod bus's; the draw and the chunks are the game's. The models are wrapped once
	 * every mod has had the bake event: see wrapModels.
	 ^/
	public static void register(IEventBus modBus) {
		modBus.addListener(ForgeFoliageHooks::registerShaders);
		MinecraftForge.EVENT_BUS.addListener(ForgeFoliageHooks::onRenderLevelStage);
		MinecraftForge.EVENT_BUS.addListener(ForgeFoliageHooks::onChunkLoad);
		MinecraftForge.EVENT_BUS.addListener(ForgeFoliageHooks::onChunkUnload);
	}

	/^*
	 * Straight after the cutout terrain, the last of the opaque layers. Embeddium fires the same stage as it draws its
	 * own layers. The camera, the frustum and the terrain's matrices come with it.
	 ^/
	private static void onRenderLevelStage(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			GpuFoliageRenderer.draw(event.getCamera().getPosition(), event.getFrustum(),
					event.getPoseStack().last().pose(), event.getProjectionMatrix());
		}
	}

	private static void onChunkLoad(ChunkEvent.Load event) {
		// Posted for the client's chunks too, as a packet fills them in; only those are of interest.
		if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk) {
			GpuFoliageRenderer.discoverChunk(level, chunk);
		}
	}

	private static void onChunkUnload(ChunkEvent.Unload event) {
		if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk) {
			GpuFoliageRenderer.forgetChunk(level, chunk);
		}
	}

	/^*
	 * Wraps the foliage's models, and hands back the ones Sway wraps but only pushes. Called once every mod has had the
	 * bake event (see ModifyBakingResultMixin), since this wrapper has to go around Sway's -- see ForgeFoliageModel -- and
	 * the mods' handlers run in no order to rely on: Forge's load order, which the dependency on Sway fixes, is not
	 * followed by ModernFix's dynamic resources, which hands the event to the mods in the order of a hash map. Plants
	 * were drawn twice wherever Sway's wrapper went around this one.
	 * <p>
	 * Each model is asked for by its id, never by walking the map: with dynamic resources asking for a model bakes it,
	 * and walking the map baked every model in the game at startup.
	 ^/
	public static void wrapModels(Map<ResourceLocation, BakedModel> models) {
		for (Block block : BuiltInRegistries.BLOCK) {
			boolean waves = GpuFoliageSplit.mayWave(block);
			// Sway wraps the model of every block it knows, the ones it only pushes and never bends as well: Snow! Real
			// Magic's snow, whose plant inside bends on its own. Its wrapper says the model is a plain one, so the snow's
			// own drawing -- the snow and the plant in it -- is skipped and the block is drawn as nothing. Those models are
			// handed back as they were.
			boolean pushedOnly = !waves && SwayAPI.isInteractive(block) && !GpuFoliageSplit.bends(block);
			if (!waves && !pushedOnly) {
				continue;
			}
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				ResourceLocation id = BlockModelShaper.stateToModelLocation(state);
				BakedModel model = models.get(id);
				if (model == null) {
					continue;
				}
				if (waves) {
					// The renderer looks models up by block state, and meshes from the model as the other mods left it.
					GpuFoliageSplit.registerGpuModel(state, model);
					models.put(id, new ForgeFoliageModel(model));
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

	/^* The model Sway wrapped, or null if its wrapper is not one this knows. ^/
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

	/^*
	 * The foliage shader is loaded with the game's own core shaders, and again on every resource reload. It is the copy
	 * made for 1.20.1, whose shader library measures fog through the view matrix.
	 ^/
	private static void registerShaders(RegisterShadersEvent event) {
		try {
			event.registerShader(
					new ShaderInstance(event.getResourceProvider(),
							new ResourceLocation(ModTemplate.MOD_ID, "foliage_legacy_1_20"),
							GpuFoliageRenderer.legacyVertexFormat()),
					GpuFoliageRenderer::onLegacyShaderLoaded);
		} catch (IOException e) {
			throw new UncheckedIOException("Could not load the foliage shader", e);
		}
	}
}
*///?}
