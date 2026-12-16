package net.karto.mc2.mc2_interactivefoliage.gpu;

//? iris {

//? >=26.2 {
//? >=26.3 {
import com.mojang.renderpearl.api.GpuFormat;
//?} else {
/*import com.mojang.blaze3d.GpuFormat;
*///?}
//?}
//? >=1.21.11 {
//? >=26.3 {
import com.mojang.renderpearl.backend.opengl.GlStateManager;
//? >=26.4 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?}
import net.irisshaders.iris.pipeline.IrisRenderPipeline;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
//?} else {
/*import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderPipeline;
*///?}
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL31;
*///?}
import com.mojang.blaze3d.vertex.BufferBuilder;
//? >=26.3 {
//? >=26.4 {
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
//?} else {
/*import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
*///?}
//?} else {
/*import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
*///?}
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.WorldRenderingPhase;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
//? >=1.21.11 {
import net.irisshaders.iris.pipeline.programs.ShaderSupplier;
//?}
//? >=26.2 {
import net.irisshaders.iris.pipeline.transform.Patch;
//?}
import net.irisshaders.iris.shaderpack.loading.ProgramId;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.irisshaders.iris.shaderpack.programs.ProgramSource;
import net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder;
import net.irisshaders.iris.vertices.IrisVertexFormats;
import net.karto.mc2.mc2_interactivefoliage.ModTemplate;
//? >=26.3 {
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.frontend.FrontendRenderPipeline;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.irisshaders.iris.api.v0.IrisShadowProgram;
//?}
import net.karto.mc2.mc2_interactivefoliage.mixin.iris.IrisRenderingPipelineAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Draws the GPU renderer's foliage through a loaded shader pack, so plants sway and get pushed exactly as without one
 * while the pack lights, shades and shadows them.
 * <p>
 * Iris replaces the program of every pipeline it knows with one of the pack's. The renderer's own pipeline is not one
 * of them, so for each pack the mod builds two programs of its own out of the pack's sources, through the very route
 * Iris builds the pack's programs: its terrain cutout program and its shadow cutout program. Both are copies; the pack's
 * own programs are never touched. After Iris has translated the vertex shader, the position the pack reads --
 * {@code iris_Position}, whether the pack wrote {@code gl_Vertex} or {@code vaPosition} -- is swapped for the same
 * position moved by {@code sway.glsl}, the file the mod's own vertex shader moves plants with. The fragment shader is
 * left as the pack wrote it.
 * <p>
 * Everything here reaches into Iris itself, so any step that goes wrong is caught, logged once, and leaves the
 * foliage to the chunk mesh until the next pack loads; the pack itself keeps working either way.
 */
public final class IrisFoliageShaders {

	/** Iris's terrain format, which a shader pack's terrain program reads, with the renderer's two values after it. */
	public static final VertexFormat FORMAT = format();

	/** Set while a program of the mod's is being built, so the hooks inside Iris change that one and no other. */
	private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> false);

	private static final Pattern POSITION_INPUT = Pattern.compile("\\bin\\s+vec3\\s+iris_Position\\s*;");
	private static final Pattern POSITION = Pattern.compile("\\biris_Position\\b");
	private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void\\s*)?\\)");
	/**
	 * The fade Iris gives a program outside Sodium's chunk shaders; see withChunkShown. Iris writes it out again once it has
	 * parsed the program, as {@code -1.0f}.
	 */
	private static final Pattern CHUNK_FADE =
			Pattern.compile("\\bconst\\s+float\\s+mc_chunkFade\\s*=\\s*-\\s*1(?:\\.0*)?[fF]?\\s*;");
	/** What the pack reads in place of its position: the same position, moved. */
	private static final String SWAYED_POSITION = "mc2_swayedPosition";

	/** Whether the renderer has handed over what drawing through a pack takes; nothing is built before. */
	private static boolean configured;
	//? >=1.21.11 {
	private static RenderPipeline pipeline;
	private static RenderPipeline shadowPipeline;
	/** Bind group layouts from 26.2, uniform descriptions before: whatever the version declares a program's uniforms with. */
	private static List<?> layouts = List.of();
	//?}

	private static IrisRenderingPipeline owner;
	//? >=26.3 {
	// Iris 1.12 builds a program only when a pipeline is drawn; what the mod holds is the shader Iris will build it from.
	private static ExtendedShader main;
	private static ExtendedShader shadow;
	//?} elif >=1.21.11 {
	/*private static GlProgram main;
	private static GlProgram shadow;
	*///?} else {
	/*private static ShaderInstance main;
	private static ShaderInstance shadow;
	/^* The mod's copies of the pack's solid terrain and solid shadow programs, for leaves drawn solid; see buildSolid. ^/
	private static ShaderInstance mainSolid;
	private static ShaderInstance shadowSolid;
	*///?}
	/** Bumped for every pack loaded, so sections meshed for the last one are meshed again with this one's block ids. */
	private static int generation;
	private static IrisCompat.ShadowDraw foliageShadowDraw;
	//? >=26.1.2 {
	private static boolean shadowCallbackRegistered;
	/**
	 * Set when the Iris installed lacks what the renderer hands its foliage over to it by -- Iris 1.11.2 on 26.2 has no
	 * shadow callback yet -- and the foliage is then left to the chunk mesh while a pack is loaded, as where the pack's
	 * programs could not be built.
	 */
	private static boolean irisTooOld;
	//?}
	//? >=1.21.11 {
	/**
	 * The renderer's pipeline for leaves drawn solid, as the game's Fast leaves are, and the mod's copies of the pack's
	 * solid terrain program and solid shadow program, which keep every pixel; null where the pack has none or they could
	 * not be built, and the leaves are then left to the chunk mesh in Fast.
	 */
	private static RenderPipeline opaquePipeline;
	//? >=26.3 {
	private static ExtendedShader mainSolid;
	private static ExtendedShader shadowSolid;
	//?} else {
	/*private static GlProgram mainSolid;
	private static GlProgram shadowSolid;
	*///?}
	//?}
	//? >=1.21.11 && <26.3 {
	/*/^* The same pipeline for the pack's shadow pass, which is one of its own before 26.3, as the cutout one is. ^/
	private static RenderPipeline shadowOpaquePipeline;
	*///?}
	//? >=26.3 {
	/** Whether Iris has been told to draw the renderer's pipeline with the pack's program; see setUp. */
	private static boolean assigned;
	//?}

	private IrisFoliageShaders() {
	}

	private static VertexFormat format() {
		//? >=26.2 {
		VertexFormat.Builder builder = VertexFormat.builder(0);
		for (VertexFormatElement element : IrisVertexFormats.TERRAIN.getElements()) {
			builder.addAttribute(element.name(), element.format());
		}
		return builder
				.addAttribute("SwayCell", GpuFormat.R32_FLOAT)
				.addAttribute("SwayWeights", GpuFormat.R32_FLOAT)
				.build();
		//?} else {
		/*return GpuFoliageRenderer.withSwayValues(IrisVertexFormats.TERRAIN);
		*///?}
	}

	/**
	 * The renderer's pipelines for drawing through a shader pack -- in the pack's own pass and into its shadow map -- and
	 * the uniform blocks they bind beyond Iris's own: the sway settings and the plant pushes.
	 */
	//? >=1.21.11 {
	static void setUp(RenderPipeline foliagePipeline, RenderPipeline foliageShadowPipeline,
			List<?> foliageLayouts, IrisCompat.ShadowDraw shadowDraw) {
		pipeline = foliagePipeline;
		shadowPipeline = foliageShadowPipeline;
		layouts = List.copyOf(foliageLayouts);
	//?} else {
	/*// Before 1.21.11 there are no pipelines: the renderer draws with the programs themselves, see program.
	static void setUp(IrisCompat.ShadowDraw shadowDraw) {
	*///?}
		configured = true;
		foliageShadowDraw = shadowDraw;
		//? >=26.3 {
		// Iris 1.12 builds its programs otherwise than 1.11, and the mod's are built the 1.12 way only.
		if (!irisTooOld && IrisFoliageShaders.class.getClassLoader()
				.getResource("net/irisshaders/iris/pipeline/GraphicsBackend.class") == null) {
			irisTooOld("Iris 1.12 or newer is needed on 26.3");
		}
		// On 26.3 Iris swaps the program of any pipeline it has been told about for the pack's own, as it does for the
		// terrain's, and builds the pipeline that draws it; the renderer then puts its own program in the pack's place in
		// that pipeline (see setFoliagePipeline). Iris keeps the shadow pass's programs apart, so the same pipeline is
		// told about for both, and turns the depth test round itself there for every pipeline. Iris refuses a pipeline
		// told about twice.
		if (!assigned) {
			assigned = true;
			IrisApi.getInstance().assignPipeline(foliagePipeline, IrisProgram.TERRAIN_CUTOUT);
			IrisApi.getInstance().assignPipelineShadow(foliagePipeline, IrisShadowProgram.SHADOW_TERRAIN_CUTOUT);
		}
		//?}
		//? >=26.1.2 {
		if (!shadowCallbackRegistered) {
			shadowCallbackRegistered = true;
			try {
				// Called by Iris in its shadow pass once the terrain is in the shadow map, with the sun's matrices and the
				// camera it rendered from.
				IrisApi.getInstance().registerShadowRenderCallback(
						(modelView, projection, cameraX, cameraY, cameraZ, tickDelta) ->
								drawShadow(modelView, projection, cameraX, cameraY, cameraZ));
			} catch (LinkageError e) {
				irisTooOld(e.toString());
			}
		}
		//?}
	}

	//? >=26.1.2 {
	private static void irisTooOld(String why) {
		irisTooOld = true;
		ModTemplate.LOGGER.warn("This Iris is older than the GPU renderer needs to draw foliage through shader packs; "
				+ "while one is loaded, foliage near the player is left to the chunk mesh and does not sway. Update Iris "
				+ "for it to sway: {}", why);
	}
	//?}

	//? >=26.3 {
	/**
	 * The renderer's pipeline for leaves drawn solid: Iris is told to draw it with the pack's solid terrain program, in
	 * whose place the mod's solid copy then goes, as for the cutout one. In the shadow pass Iris's state is the cutout
	 * shadow's, which is all it names for terrain there; the program put in its place is the mod's solid shadow copy.
	 */
	static void setUpOpaque(RenderPipeline foliageOpaquePipeline) {
		if (opaquePipeline == null) {
			opaquePipeline = foliageOpaquePipeline;
			IrisApi.getInstance().assignPipeline(foliageOpaquePipeline, IrisProgram.TERRAIN_SOLID);
			IrisApi.getInstance().assignPipelineShadow(foliageOpaquePipeline, IrisShadowProgram.SHADOW_TERRAIN_CUTOUT);
		}
	}
	//?} elif >=1.21.11 {
	/*/^*
	 * The renderer's pipelines for leaves drawn solid, in the pack's own pass and in its shadow pass: drawn with the mod's
	 * solid copies, as the cutout ones are with the cutout copies; see programFor.
	 ^/
	static void setUpOpaque(RenderPipeline foliageOpaquePipeline, RenderPipeline foliageShadowOpaquePipeline) {
		opaquePipeline = foliageOpaquePipeline;
		shadowOpaquePipeline = foliageShadowOpaquePipeline;
	}
	*///?}

	/** Whether the loaded pack's solid programs are built, so leaves can be drawn solid through it. */
	static boolean hasOpaquePrograms() {
		return owner != null && mainSolid != null && (shadow == null || shadowSolid != null);
	}

	/**
	 * Draws the foliage into the shadow map, in the middle of Iris's shadow pass once the terrain is in it. From 26.1.2
	 * Iris calls this through its shadow render callback; before, it has none, and ShadowRendererMixin calls it at the same
	 * point. The shadow pass comes before the terrain, where the programs are built: in the first frame of a pack loaded
	 * again -- its settings changed -- the programs are still the last pack's, whose images Iris has destroyed, and
	 * nothing is drawn.
	 */
	public static void drawShadow(org.joml.Matrix4f modelView, org.joml.Matrix4f projection,
			double cameraX, double cameraY, double cameraZ) {
		if (owner != null && shadow != null && foliageShadowDraw != null
				&& Iris.getPipelineManager().getPipelineNullable() == owner) {
			foliageShadowDraw.draw(modelView, projection, cameraX, cameraY, cameraZ);
		}
	}

	/** Whether Iris is drawing the pack's shadow map right now. */
	static boolean renderingShadows() {
		return IrisApi.getInstance().isRenderingShadowPass();
	}

	static boolean shaderPackInUse() {
		return IrisApi.getInstance().isShaderPackInUse();
	}

	/**
	 * Builds the programs for the pack loaded now, once per pack, and returns whether there are programs to draw with.
	 * Called on the render thread each frame the renderer draws through a pack: a pack can load before the renderer
	 * is ever used, and building here rather than as it loads never depends on which comes first.
	 */
	static boolean ready() {
		//? >=26.1.2 {
		if (irisTooOld) {
			return false;
		}
		//?}
		if (!configured || !(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline current)) {
			// The pack was turned off: its programs go with it.
			if (owner != null) {
				closePrograms();
				owner = null;
			}
			return false;
		}
		if (current != owner) {
			closePrograms();
			owner = current;
			generation++;
			build(current);
		}
		return main != null;
	}

	static int generation() {
		return generation;
	}

	//? >=1.21.11 {
	/** The program one of the renderer's pipelines draws with, or null for any other pipeline, left to Iris. */
	//? >=26.3 {
	public static ExtendedShader programFor(RenderPipeline requested) {
	//?} else {
	/*public static GlProgram programFor(RenderPipeline requested) {
	*///?}
		if (requested == null || Iris.getPipelineManager().getPipelineNullable() != owner) {
			return null;
		}
		if (requested == pipeline) {
			return main;
		}
		if (requested == opaquePipeline) {
			return mainSolid;
		}
		//? <26.3 {
		/*if (requested == shadowOpaquePipeline) {
			return shadowSolid;
		}
		*///?}
		return requested == shadowPipeline ? shadow : null;
	}
	//?} else {
	/*/^* The program the renderer draws foliage with in the pack's own pass, or in its shadow pass; solid leaves' if asked. ^/
	static ShaderInstance program(boolean shadowPass, boolean solid) {
		if (solid) {
			return shadowPass ? shadowSolid : mainSolid;
		}
		return shadowPass ? shadow : main;
	}

	/^*
	 * Sets what the mod's part of a program reads, once the program is applied: none of it is among the uniforms a shader
	 * instance knows, which Iris lists itself, so each is set on the program directly.
	 ^/
	static void setSwayUniforms(ShaderInstance program, float intensity, float calmSway, float edgeMinX, float edgeMinZ,
			float edgeMaxX,
			float edgeMaxZ, int cameraX, int cameraY, int cameraZ, float offsetX, float offsetY, float offsetZ,
			float gameTime, org.joml.Vector4f weather, org.joml.Vector3f subLevelDown, float subLevelWindX,
			float subLevelWindZ, org.joml.Vector3f subLevelHang) {
		int id = program.getId();
		// What a sub-level's foliage goes by, all zero for the world's; see sublevel.glsl.
		GL20.glUniform3f(GL20.glGetUniformLocation(id, "mc2_SubLevelDown"), subLevelDown.x, subLevelDown.y, subLevelDown.z);
		GL20.glUniform2f(GL20.glGetUniformLocation(id, "mc2_SubLevelWind"), subLevelWindX, subLevelWindZ);
		GL20.glUniform3f(GL20.glGetUniformLocation(id, "mc2_SubLevelHang"), subLevelHang.x, subLevelHang.y, subLevelHang.z);
		GL20.glUniform1f(GL20.glGetUniformLocation(id, "mc2_SwayIntensity"), intensity);
		GL20.glUniform1f(GL20.glGetUniformLocation(id, "mc2_CalmSway"), calmSway);
		GL20.glUniform4f(GL20.glGetUniformLocation(id, "mc2_SwayEdge"), edgeMinX, edgeMinZ, edgeMaxX, edgeMaxZ);
		GL20.glUniform3i(GL20.glGetUniformLocation(id, "mc2_CameraBlockPos"), cameraX, cameraY, cameraZ);
		GL20.glUniform3f(GL20.glGetUniformLocation(id, "mc2_CameraOffset"), offsetX, offsetY, offsetZ);
		GL20.glUniform1f(GL20.glGetUniformLocation(id, "mc2_GameTime"), gameTime);
		GL20.glUniform4f(GL20.glGetUniformLocation(id, "mc2_Weather"), weather.x, weather.y, weather.z, weather.w);
	}
	*///?}

	static boolean hasShadowProgram() {
		return shadow != null;
	}

	/**
	 * Tells Iris which block the next vertices belong to, as it is told for the chunk mesh, so the pack sees the same
	 * block ids, light emission and block centres on foliage the renderer draws.
	 */
	static void beginBlock(BufferBuilder builder, BlockState state, int x, int y, int z) {
		Object2IntMap<BlockState> ids = WorldRenderingSettings.INSTANCE.getBlockStateIds();
		if (ids != null && (Object) builder instanceof BlockSensitiveBufferBuilder blocks) {
			//? >=1.21.1 {
			blocks.beginBlock(ids.getOrDefault(state, -1), (byte) 0, (byte) state.getLightEmission(), x, y, z);
			//?} else {
			/*// Before 1.21.1 ids are shorts and no light emission is written; Iris passes -1 for the render type of a block.
			blocks.beginBlock((short) ids.getOrDefault(state, -1), (short) -1, x, y, z);
			*///?}
		}
	}

	static void endBlock(BufferBuilder builder) {
		if ((Object) builder instanceof BlockSensitiveBufferBuilder blocks) {
			blocks.endBlock();
		}
	}

	/** Marks what the renderer draws as terrain cutout for the pack, which some packs read to tell passes apart. */
	static Object beginTerrainPhase() {
		WorldRenderingPipeline current = Iris.getPipelineManager().getPipelineNullable();
		if (current == null) {
			return null;
		}
		WorldRenderingPhase previous = current.getPhase();
		current.setPhase(WorldRenderingPhase.TERRAIN_CUTOUT);
		return previous;
	}

	/**
	 * Inside {@link #beginTerrainPhase}: marks what is drawn next as solid terrain or cutout terrain for the pack, as the
	 * chunk mesh's own layers are marked.
	 */
	static void setTerrainPhase(boolean solid) {
		WorldRenderingPipeline current = Iris.getPipelineManager().getPipelineNullable();
		if (current != null) {
			current.setPhase(solid ? WorldRenderingPhase.TERRAIN_SOLID : WorldRenderingPhase.TERRAIN_CUTOUT);
		}
	}

	/** Takes what {@link #beginTerrainPhase} returned, typed loosely so callers never name Iris's classes. */
	static void endTerrainPhase(Object previous) {
		WorldRenderingPipeline current = Iris.getPipelineManager().getPipelineNullable();
		if (current != null && previous instanceof WorldRenderingPhase phase) {
			current.setPhase(phase);
		}
	}

	/**
	 * The name a program of the mod's is built under. From 26.3 it is the name Iris builds the pack's own program for the
	 * same key under: Iris keeps the attachments a program draws to by name, decides them while it builds the pack's
	 * programs, and refuses new ones after, and the mod's copy draws to the very ones the pack's does; see
	 * WorldRenderTargetsMixin.
	 */
	private static String programName(String own, ShaderKey key) {
		//? >=26.3 {
		return key.getName();
		//?} else {
		/*return own;
		*///?}
	}

	/** Builds the mod's two programs for a pack; on any failure leaves none, and says why once. */
	private static void build(IrisRenderingPipeline created) {
		IrisRenderingPipelineAccessor access = (IrisRenderingPipelineAccessor) created;
		BUILDING.set(true);
		try {
			Optional<ProgramSource> terrain = access.mc2$resolver().resolve(ProgramId.TerrainCutout);
			if (terrain.isEmpty()) {
				ModTemplate.LOGGER.warn("The shader pack has no terrain program; foliage near the player is left to "
						+ "the chunk mesh while it is loaded");
				return;
			}
			//? >=1.21.11 {
			main = finish(access.mc2$createShader(programName("mc2_foliage", ShaderKey.TERRAIN_CUTOUT), ShaderKey.TERRAIN_CUTOUT, terrain.get(),
					ProgramId.TerrainCutout, ShaderKey.TERRAIN_CUTOUT.getAlphaTest(), FORMAT,
					ShaderKey.TERRAIN_CUTOUT.getFogMode(), false, false, false, false, false
					//? >=26.2 {
					, Patch.VANILLA
					//?}
			));
			//?} elif >=1.21.1 {
			/*main = finish(access.mc2$createShader("mc2_foliage", terrain.get(), ProgramId.TerrainCutout,
					ShaderKey.TERRAIN_CUTOUT.getAlphaTest(), FORMAT, ShaderKey.TERRAIN_CUTOUT.getFogMode(),
					false, false, false, false, false));
			*///?} else {
			/*main = finish(access.mc2$createShader("mc2_foliage", terrain.get(), ProgramId.TerrainCutout,
					ShaderKey.TERRAIN_CUTOUT.getAlphaTest(), FORMAT, ShaderKey.TERRAIN_CUTOUT.getFogMode(),
					false, false, false, false));
			*///?}
			if (access.mc2$shadowRenderTargets() != null) {
				Optional<ProgramSource> shadowSource = access.mc2$resolver().resolve(ProgramId.ShadowCutout);
				if (shadowSource.isPresent()) {
					//? >=1.21.11 {
					shadow = finish(access.mc2$createShadowShader(programName("mc2_foliage_shadow", ShaderKey.SHADOW_TERRAIN_CUTOUT),
							ShaderKey.SHADOW_TERRAIN_CUTOUT,
							shadowSource.get(), ProgramId.ShadowCutout, ShaderKey.SHADOW_TERRAIN_CUTOUT.getAlphaTest(),
							FORMAT, false, false, false, false
							//? >=26.2 {
							, Patch.VANILLA
							//?}
					));
					//?} elif >=1.21.1 {
					/*shadow = finish(access.mc2$createShadowShader("mc2_foliage_shadow", shadowSource.get(),
							ProgramId.ShadowCutout, ShaderKey.SHADOW_TERRAIN_CUTOUT.getAlphaTest(), FORMAT,
							false, false, false, false));
					*///?} else {
					/*shadow = finish(access.mc2$createShadowShader("mc2_foliage_shadow", shadowSource.get(),
							ProgramId.ShadowCutout, ShaderKey.SHADOW_TERRAIN_CUTOUT.getAlphaTest(), FORMAT,
							false, false, false));
					*///?}
				}
			}
			buildSolid(access);
		} catch (Throwable e) {
			closePrograms();
			ModTemplate.LOGGER.error("Could not build the foliage programs for this shader pack; foliage near the "
					+ "player is left to the chunk mesh while it is loaded", e);
		} finally {
			BUILDING.set(false);
		}
	}

	//? >=1.21.11 {
	/**
	 * Builds the mod's copies of the pack's solid terrain and solid shadow programs, as Iris builds the pack's own for
	 * its solid terrain: the same sources with the alpha test off. A failure here leaves the cutout programs as they
	 * are and only the solid ones out, so Fast leaves stay with the chunk mesh under this pack.
	 */
	private static void buildSolid(IrisRenderingPipelineAccessor access) {
		try {
			Optional<ProgramSource> terrain = access.mc2$resolver().resolve(ProgramId.TerrainSolid);
			if (terrain.isEmpty()) {
				return;
			}
			// The type is the program on the versions before 26.3, the shader Iris builds it from on 26.3.
			var solid = finish(access.mc2$createShader(programName("mc2_foliage_solid", ShaderKey.TERRAIN_SOLID), ShaderKey.TERRAIN_SOLID, terrain.get(),
					ProgramId.TerrainSolid, ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT,
					ShaderKey.TERRAIN_SOLID.getFogMode(), false, false, false, false, false
					//? >=26.2 {
					, Patch.VANILLA
					//?}
			));
			//? >=26.3 {
			ExtendedShader solidShadow = null;
			//?} else {
			/*GlProgram solidShadow = null;
			*///?}
			if (shadow != null) {
				Optional<ProgramSource> shadowSource = access.mc2$resolver().resolve(ProgramId.ShadowSolid);
				if (shadowSource.isEmpty()) {
					solid.close();
					return;
				}
				// Keyed as the cutout shadow, the one terrain shadow Iris names for vanilla's format; the source and the
				// alpha test are the solid shadow's.
				solidShadow = finish(access.mc2$createShadowShader(
						programName("mc2_foliage_shadow_solid", ShaderKey.SHADOW_TERRAIN_CUTOUT), ShaderKey.SHADOW_TERRAIN_CUTOUT, shadowSource.get(), ProgramId.ShadowSolid,
						ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT, false, false, false, false
						//? >=26.2 {
						, Patch.VANILLA
						//?}
				));
			}
			mainSolid = solid;
			shadowSolid = solidShadow;
		} catch (Throwable e) {
			closeSolidPrograms();
			ModTemplate.LOGGER.warn("Could not build the solid foliage programs for this shader pack; Fast leaves near "
					+ "the player are left to the chunk mesh while it is loaded", e);
		}
	}

	private static void closeSolidPrograms() {
		if (mainSolid != null) {
			mainSolid.close();
			mainSolid = null;
		}
		if (shadowSolid != null) {
			shadowSolid.close();
			shadowSolid = null;
		}
	}
	//?}


	//? >=1.21.11 {
	//? >=26.3 {
	/**
	 * Takes the shader Iris made for one of the mod's programs and has Iris build it now, for every phase it can be drawn
	 * in, so a program that does not compile or link fails here, where it is caught and the foliage is left to the chunk
	 * mesh, and not in the middle of a frame. Iris 1.12 builds a program only when a pipeline is first drawn with it,
	 * and knows the program's uniform blocks by what the shader's source declares, so the sway's -- named for the
	 * renderer's own uniforms, with Iris's prefix -- are bound by Iris itself as it draws.
	 */
	private static ExtendedShader finish(ShaderSupplier supplier) {
		ExtendedShader shader = supplier.shader().get();
		try {
			shader.prepare();
			Iris.getRenderBackend().finishCompilation();
		} catch (Throwable e) {
			shader.close();
			throw e;
		}
		return shader;
	}

	/**
	 * Sets the pipeline to draw the foliage with through the pack on the pass: the one Iris built around the pack's
	 * shader for the renderer's pipeline, made again around the mod's shader, as Iris makes it for its own. Iris builds
	 * the program, ties the attributes, the uniforms and the state, and keeps the result for the next time. In Iris's
	 * shadow pass the shader is the mod's shadow one, as Iris's is the pack's shadow one there. Where the mod has no
	 * shader, the pack's own is drawn with, unswayed. For leaves drawn solid, the mod's solid copies, for the pipeline
	 * Iris built for the renderer's solid one.
	 * <p>
	 * Iris's pass looks the pack's own shader up again as the pipeline is set, and would put it back in place of the
	 * mod's: the lookup is answered with the mod's while it is set, and only then; see ShaderMapMixin.
	 */
	static void setFoliagePipeline(RenderPass pass, CompiledRenderPipeline iris, boolean solid) {
		ExtendedShader shader = IrisApi.getInstance().isRenderingShadowPass()
				? (solid ? shadowSolid : shadow) : (solid ? mainSolid : main);
		if (shader == null || shader.isClosed() || !(iris instanceof FrontendRenderPipeline frontend)
				|| !(frontend.backendRenderPipeline() instanceof IrisRenderPipeline irisPipeline)) {
			pass.setPipeline(iris);
			return;
		}
		forced = shader;
		try {
			pass.setPipeline(shader.override(irisPipeline.source(), frontend));
		} finally {
			forced = null;
		}
	}

	/** Set only while setFoliagePipeline sets the mod's pipeline on a pass. */
	private static ExtendedShader forced;

	/** The mod's shader Iris is to use in place of the pack's for the pipeline being set, or null. */
	public static ExtendedShader forcedShader() {
		return forced;
	}
	//?} else {
	/*/^* Links the program Iris compiled, or fails the same way Iris would for one of the pack's own. ^/
	private static GlProgram finish(ShaderSupplier supplier) {
		int program = supplier.id().program();
		// 35714 is GL_LINK_STATUS.
		if (GlStateManager.glGetProgrami(program, 35714) == 0) {
			throw new IllegalStateException("Linking failed: " + GlStateManager.glGetProgramInfoLog(program, 32768));
		}
		return supplier.shader().get();
	}
	*///?}

	private static void closePrograms() {
		closeSolidPrograms();
		if (main != null) {
			main.close();
			main = null;
		}
		if (shadow != null) {
			shadow.close();
			shadow = null;
		}
	}
	//?} else {
	/*/^*
	 * Checks the program Iris linked, which only logs a failure before 1.21.11, and ties the plant pushes' uniform block
	 * to the binding the renderer uploads them to, as the mod's own shader's is.
	 ^/
	private static ShaderInstance finish(ShaderInstance program) {
		int id = program.getId();
		if (GlStateManager.glGetProgrami(id, 35714) == 0) {
			throw new IllegalStateException("Linking failed: " + GlStateManager.glGetProgramInfoLog(id, 32768));
		}
		int index = GL31.glGetUniformBlockIndex(id, "FoliageInteraction");
		if (index != GL31.GL_INVALID_INDEX) {
			GL31.glUniformBlockBinding(id, index, GpuFoliageRenderer.INTERACTION_BINDING);
		}
		return program;
	}

	// Iris keeps every program it builds and closes them with the pack, so the mod only lets go of its copies.
	private static void closePrograms() {
		main = null;
		shadow = null;
		mainSolid = null;
		shadowSolid = null;
	}

	/^*
	 * Builds the mod's copies of the pack's solid terrain and solid shadow programs, as Iris builds the pack's own for
	 * its solid terrain: the same sources with the alpha test off. A failure here leaves the cutout programs as they
	 * are and only the solid ones out, so Fast leaves stay with the chunk mesh under this pack.
	 ^/
	private static void buildSolid(IrisRenderingPipelineAccessor access) {
		try {
			Optional<ProgramSource> terrain = access.mc2$resolver().resolve(ProgramId.TerrainSolid);
			if (terrain.isEmpty()) {
				return;
			}
			//? >=1.21.1 {
			ShaderInstance solid = finish(access.mc2$createShader("mc2_foliage_solid", terrain.get(),
					ProgramId.TerrainSolid, ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT,
					ShaderKey.TERRAIN_SOLID.getFogMode(), false, false, false, false, false));
			//?} else {
			/^ShaderInstance solid = finish(access.mc2$createShader("mc2_foliage_solid", terrain.get(),
					ProgramId.TerrainSolid, ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT,
					ShaderKey.TERRAIN_SOLID.getFogMode(), false, false, false, false));
			^///?}
			ShaderInstance solidShadow = null;
			if (shadow != null) {
				Optional<ProgramSource> shadowSource = access.mc2$resolver().resolve(ProgramId.ShadowSolid);
				if (shadowSource.isEmpty()) {
					return;
				}
				//? >=1.21.1 {
				solidShadow = finish(access.mc2$createShadowShader("mc2_foliage_shadow_solid", shadowSource.get(),
						ProgramId.ShadowSolid, ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT,
						false, false, false, false));
				//?} else {
				/^solidShadow = finish(access.mc2$createShadowShader("mc2_foliage_shadow_solid", shadowSource.get(),
						ProgramId.ShadowSolid, ShaderKey.TERRAIN_SOLID.getAlphaTest(), FORMAT,
						false, false, false));
				^///?}
			}
			mainSolid = solid;
			shadowSolid = solidShadow;
		} catch (Throwable e) {
			ModTemplate.LOGGER.warn("Could not build the solid foliage programs for this shader pack; Fast leaves near "
					+ "the player are left to the chunk mesh while it is loaded", e);
		}
	}
	*///?}

	/** Whether a program of the mod's is being built on this thread. */
	public static boolean isBuilding() {
		return BUILDING.get();
	}

	//? >=1.21.11 {
	/** The uniform blocks the mod's programs bind on top of Iris's. */
	@SuppressWarnings("unchecked")
	public static <T> List<T> withFoliageLayouts(List<T> irisLayouts) {
		List<T> all = new ArrayList<>(irisLayouts);
		all.addAll((List<T>) layouts);
		return all;
	}
	//?}

	/**
	 * The pack's vertex shader, as Iris translated it, reading a moved position in place of its own: the position
	 * input is kept under its name, since Iris binds it by that name, and every use of it reads the moved one instead,
	 * which a {@code main} of the mod's sets before running the pack's.
	 */
	public static String patchVertex(String vertex) {
		if (count(POSITION_INPUT, vertex) != 1) {
			throw new IllegalStateException("Expected one position input in the translated vertex shader");
		}
		if (count(MAIN, vertex) != 1) {
			throw new IllegalStateException("Expected one main function in the translated vertex shader");
		}
		String patched = POSITION.matcher(vertex).replaceAll(SWAYED_POSITION);
		patched = patched.replaceFirst("\\bin\\s+vec3\\s+" + SWAYED_POSITION + "\\s*;",
				"in vec3 iris_Position;\nvec3 " + SWAYED_POSITION + ";");
		patched = MAIN.matcher(patched).replaceFirst("void mc2_packMain()");
		return patched + "\n" + SWAY_SHADER;
	}

	/**
	 * The chunk's fade-in as a chunk already in view. Iris hands a program outside Sodium's chunk shaders -- as this copy
	 * is -- a fade of -1, where Sodium's chunks read 1 once they are in. Complementary keeps the fade in a buffer and
	 * fogs anything still fading toward the sky's colour, the more the farther away; at -1 the foliage it drew past a
	 * chunk and a half was washed out to the fog's colour (GitHub issue 30). Packs that never read it are left as they
	 * were, and so is an Iris that declares no fade.
	 */
	public static String withChunkShown(String source) {
		return CHUNK_FADE.matcher(source).replaceAll("const float mc_chunkFade = 1.0;");
	}

	private static int count(Pattern pattern, String text) {
		Matcher matcher = pattern.matcher(text);
		int found = 0;
		while (matcher.find()) {
			found++;
		}
		return found;
	}

	/**
	 * What is appended to the pack's vertex shader. The blocks are named with Iris's prefix, which it adds when it
	 * looks a program's uniform blocks up, and they hold what the mod's own vertex shader reads under the same names.
	 */
	//? >=1.21.11 {
	private static final String SWAY_SHADER = """
			// Added by MC2 - Interactive Foliage: the foliage it draws sways as it does without a shader pack.
			in float SwayCell;
			in float SwayWeights;
			layout(std140) uniform iris_FoliageSway {
			    float mc2_SwayIntensity;
			    float mc2_CalmSway;
			    vec4 mc2_SwayEdge;
			    vec4 mc2_Weather;
			};
			// The size is written out: Iris 1.12 takes the blocks apart and puts them back, and a macro defined above one
			// is not there for it to read where the block lands.
			layout(std140) uniform iris_FoliageInteraction {
			    int mc2_CellCount;
			    vec4 mc2_CellBoundsMin;
			    vec4 mc2_CellBoundsMax;
			    vec4 mc2_CellPosition[128];
			    vec4 mc2_CellForce[128];
			};
			""" + readSway() + """

			void main() {
			    vec3 mc2_offset = iris_transforms.ModelOffset;
			    mc2_swayedPosition = mc2_sway(iris_Position + mc2_offset, mc2_offset, iris_globalInfo.CameraBlockPos,
			            iris_globalInfo.CameraOffset, iris_globalInfo.GameTime, SwayCell, SwayWeights) - mc2_offset;
			    mc2_packMain();
			}
			""";
	//?} else {
	/*// Before 1.21.11 a program reads loose uniforms, and the region's offset is Iris's chunk offset. The pushes' block
	// keeps the name the mod's own shader gives it, and is bound by index rather than looked up through Iris.
	private static final String SWAY_SHADER = """
			// Added by MC2 - Interactive Foliage: the foliage it draws sways as it does without a shader pack.
			in float SwayCell;
			in float SwayWeights;
			uniform float mc2_SwayIntensity;
			uniform float mc2_CalmSway;
			uniform vec4 mc2_SwayEdge;
			uniform vec4 mc2_Weather;
			uniform ivec3 mc2_CameraBlockPos;
			uniform vec3 mc2_CameraOffset;
			uniform float mc2_GameTime;
			#define MC2_MAX_CELLS 128
			layout(std140) uniform FoliageInteraction {
			    int mc2_CellCount;
			    vec4 mc2_CellBoundsMin;
			    vec4 mc2_CellBoundsMax;
			    vec4 mc2_CellPosition[MC2_MAX_CELLS];
			    vec4 mc2_CellForce[MC2_MAX_CELLS];
			};
			""" + SubLevelFoliageShader.withSway(readSway(), false) + """

			void main() {
			    vec3 mc2_offset = iris_ChunkOffset;
			    mc2_swayedPosition = """ + SubLevelFoliageShader.BEND_OPEN + """
			            mc2_sway(iris_Position + mc2_offset, mc2_offset, mc2_CameraBlockPos,
			            mc2_CameraOffset, mc2_GameTime, SwayCell, SwayWeights)""" + SubLevelFoliageShader.BEND_CLOSE + """
			             - mc2_offset;
			    mc2_packMain();
			}
			""";
	*///?}

	private static String readSway() {
		String path = "/assets/" + ModTemplate.MOD_ID + "/shaders/include/sway.glsl";
		try (InputStream in = IrisFoliageShaders.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("Missing " + path);
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalStateException("Could not read " + path, e);
		}
	}
}
//?}
