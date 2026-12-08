package net.karto.mc2.mc2_interactivefoliage;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

//? >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The blocks Sway does not bend that the GPU renderer still draws and waves: they sway in calm weather and move with
 * the weather's wind, and nothing pushes them.
 * <p>
 * Chosen by the author, not the player, and laid out by group rather than by mod: each group gathers vanilla's blocks
 * and every mod's together, so a group can be switched on or off as a whole. A block of a mod that is not installed, or
 * of a version that does not have it, is skipped. Tags get their own section, apart from the blocks named one by one.
 */
public final class WavingWhitelist {

	/**
	 * The groups of the whitelist, each with how hard its blocks wave, and how.
	 * <p>
	 * A plant waves more the higher above its base, so small blocks that sit low, like petals, barely move at a plant's
	 * strength and are given more. A field group waves as a whole instead: every vertex by where it is in the world, the
	 * same wherever it is shared, so blocks that touch -- a tree's leaves -- move together and never part.
	 */
	public enum Group {
		/** Ground plants and other small blocks: always on. Waves like a plant, twice as hard. */
		GENERAL(2.0F, false),
		/**
		 * Leaves: the player can switch them off (waving leaves). Waves as a field, a fifth as far as a plant's tip. The
		 * shaders' MC2_LEAVES_WAVE must match it: blocks hanging on the leaves move with them at that weight.
		 */
		LEAVES(0.20F, true);

		/** How hard the group's blocks wave: a multiple of a plant's sway, or for a field, of its tip's. */
		private final float intensity;
		/** Whether the group's blocks wave as a field rather than from their base. */
		private final boolean field;

		Group(float intensity, boolean field) {
			this.intensity = intensity;
			this.field = field;
		}

		/** Whether the group's blocks wave now: leaves only while they do; see leavesWave(). */
		boolean enabled() {
			return this != LEAVES || leavesWave();
		}
	}

	private static final Map<Block, Group> BLOCKS = new IdentityHashMap<>();
	/** The blocks that follow the leaves; see followLeaves(). */
	private static final Set<Block> FOLLOWERS = Collections.newSetFromMap(new IdentityHashMap<>());
	/**
	 * Whether the game draws leaves see-through, as its Fancy leaves do, as the renderer last saw: Fast leaves are drawn
	 * solid, and leaves the renderer waved would show their holes, so they are left to the game then -- unless the
	 * renderer can draw them solid too; see {@link #opaqueLeavesDrawn}.
	 */
	private static volatile boolean cutoutLeaves = true;
	/**
	 * Whether the renderer can draw leaves solid, as the game's Fast leaves are, with what draws the chunks now: only where
	 * it has a pipeline that keeps every pixel for each way it may draw them. As the renderer last saw.
	 */
	private static volatile boolean opaqueLeavesDrawn;
	/** The blocks that rest on the leaves; see restOnLeaves(). */
	private static final Set<Block> RESTING = Collections.newSetFromMap(new IdentityHashMap<>());
	/** Set once the lists are read; models are baked on several threads at once, so they are read under a lock. */
	private static volatile boolean resolved;

	private WavingWhitelist() {
	}

	/** Whether the GPU renderer waves this block now, although Sway does not bend it: listed, and its group on. */
	public static boolean contains(Block block) {
		if (!listed(block)) {
			return false;
		}
		return BLOCKS.get(block).enabled();
	}

	/**
	 * Whether this block is on the whitelist, its group on or not. Asked as models are baked, when every block of every
	 * mod is registered: a listed block's models are wrapped either way, so a group can be switched on or off in a world
	 * without baking them again.
	 */
	public static boolean listed(Block block) {
		if (!resolved) {
			resolve();
		}
		return BLOCKS.containsKey(block);
	}

	private static synchronized void resolve() {
		if (resolved) {
			return;
		}
		general();
		leaves();
		followLeaves();
		tags();
		restOnLeaves();
		Map<Group, Integer> counts = new EnumMap<>(Group.class);
		for (Group group : BLOCKS.values()) {
			counts.merge(group, 1, Integer::sum);
		}
		ModTemplate.LOGGER.info("Waving whitelist: {}, following the leaves: {}, resting on them: {}", counts,
				FOLLOWERS.size(), RESTING.size());
		resolved = true;
	}

	/** How hard this block waves: its group's intensity, or 1 for a block not on the whitelist. */
	public static float intensityOf(Block block) {
		Group group = contains(block) ? BLOCKS.get(block) : null;
		return group == null ? 1.0F : group.intensity;
	}

	/** How hard a block resting on the leaves waves while it lies on one: as hard as the leaves; see restsOnLeaves. */
	public static float restingIntensity() {
		return Group.LEAVES.intensity;
	}

	/**
	 * Whether this block waves as a field, as a tree's leaves do. A block resting on a leaf waves as one there too, but
	 * that depends on where it lies; see restsOnLeaves.
	 */
	public static boolean wavesAsField(Block block) {
		Group group = contains(block) ? BLOCKS.get(block) : null;
		return group != null && group.field;
	}

	/** Whether this block follows the leaves: waves as hard as they do while they wave, and not at all else. */
	public static boolean followsLeaves(Block block) {
		if (!resolved) {
			resolve();
		}
		return FOLLOWERS.contains(block);
	}


	/**
	 * Whether this block rests on the leaves: lying on top of one while they wave, it is drawn and waved with them, as
	 * a field; anywhere else it stays as it is, or waves as its group says. See restOnLeaves().
	 */
	public static boolean restsOnLeaves(Block block) {
		if (!resolved) {
			resolve();
		}
		return RESTING.contains(block);
	}

	/**
	 * Whether the leaves wave now: the player has them on, and the game draws them see-through (Fancy leaves) or the
	 * renderer can draw them solid as the game does (Fast leaves).
	 */
	public static boolean leavesWave() {
		return FoliageSettings.wavingLeaves() && (cutoutLeaves || opaqueLeavesDrawn);
	}

	/** Whether the leaves the renderer draws are drawn solid, as the game's Fast leaves are: every pixel kept. */
	public static boolean opaqueLeaves() {
		return !cutoutLeaves && opaqueLeavesDrawn;
	}

	/** Whether the leaves can wave with the game's leaves as they are now: Fancy, or Fast where the renderer draws them. */
	public static boolean leavesCanWave() {
		return gameCutoutLeaves() || opaqueLeavesDrawn;
	}

	/** Whether the game draws leaves see-through now, as its Fancy leaves do. Read on the render thread. */
	public static boolean gameCutoutLeaves() {
		//? >=1.21.11 {
		return net.minecraft.client.Minecraft.getInstance().options.cutoutLeaves().get();
		//?} else {
		/*// Sodium and Embeddium have leaves of their own, Default, Fancy or Fast, which decide over the graphics setting.
		Boolean sodium = sodiumFancyLeaves();
		return sodium != null ? sodium : net.minecraft.client.Minecraft.useFancyGraphics();
		*///?}
	}

	//? <1.21.11 {
	/*/^* Where Sodium keeps its leaves quality: its options, their quality settings, the leaves' and how it is asked. ^/
	private static boolean sodiumSought;
	private static java.lang.reflect.Method sodiumOptions;
	private static java.lang.reflect.Field sodiumQuality;
	private static java.lang.reflect.Field sodiumLeaves;
	private static java.lang.reflect.Method sodiumIsFancy;

	/^*
	 * Whether Sodium (or Embeddium, which keeps Sodium's names) draws leaves Fancy, its own setting read against the
	 * graphics setting as Sodium reads it; null without either, or where it is not where it is looked for.
	 ^/
	private static Boolean sodiumFancyLeaves() {
		if (!sodiumSought) {
			sodiumSought = true;
			for (String name : new String[] {"net.caffeinemc.mods.sodium.client.SodiumClientMod",
					"me.jellysquid.mods.sodium.client.SodiumClientMod"}) {
				try {
					Class<?> mod = Class.forName(name, false, WavingWhitelist.class.getClassLoader());
					java.lang.reflect.Method options = mod.getMethod("options");
					java.lang.reflect.Field quality = options.getReturnType().getField("quality");
					java.lang.reflect.Field leaves = quality.getType().getField("leavesQuality");
					java.lang.reflect.Method isFancy = leaves.getType().getMethod("isFancy",
							net.minecraft.client.GraphicsStatus.class);
					sodiumOptions = options;
					sodiumQuality = quality;
					sodiumLeaves = leaves;
					sodiumIsFancy = isFancy;
					break;
				} catch (ReflectiveOperationException | LinkageError e) {
					// Not this one.
				}
			}
		}
		if (sodiumIsFancy == null) {
			return null;
		}
		try {
			Object leaves = sodiumLeaves.get(sodiumQuality.get(sodiumOptions.invoke(null)));
			return (Boolean) sodiumIsFancy.invoke(leaves,
					net.minecraft.client.Minecraft.getInstance().options.graphicsMode().get());
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}
	*///?}

	/**
	 * Follows the game's leaves, Fancy or Fast, and whether the renderer can draw them solid, once a frame; returns whether
	 * either changed, and with it which leaves the renderer draws, or how.
	 */
	public static boolean followGameLeaves(boolean canDrawOpaque) {
		boolean cutout = gameCutoutLeaves();
		if (cutout == cutoutLeaves && canDrawOpaque == opaqueLeavesDrawn) {
			return false;
		}
		cutoutLeaves = cutout;
		opaqueLeavesDrawn = canDrawOpaque;
		return true;
	}

	/** Whether this block is one of the leaves group's, whether they wave now or not. */
	public static boolean isLeaves(Block block) {
		return listed(block) && BLOCKS.get(block) == Group.LEAVES;
	}

	// ==================================================================
	// Group: GENERAL -- ground plants and other small blocks, always on
	// ==================================================================

	private static void general() {
		// Vanilla
		add(Group.GENERAL,
				"minecraft:wildflowers",
				"minecraft:pink_petals"
		);
		// Biomes O' Plenty
		add(Group.GENERAL,
				"biomesoplenty:white_petals",
				"biomesoplenty:purple_wildflowers",
				"biomesoplenty:wildflower",
				"biomesoplenty:clover",
				"biomesoplenty:huge_clover_petal"

		);
		// No Mans Land
		add(Group.GENERAL,
				"nomansland:clover_patch"

		);
		// Sweety's Garden
		add(Group.GENERAL,
				"sweety_garden:hepatica",
				"sweety_garden:purple_shamrock",
				"sweety_garden:wood_anemone",
				"sweety_garden:wood_sorrel"
		);
		// Sizeable Foliage: one block draws a whole big bush and the blocks around it are empty parts, so they wave
		// without Sway pushing them. The part is listed for the top a grown big bush draws from the block over it, which
		// stands on the bush and so sways with it as one column.
		add(Group.GENERAL,
				"sizeable_foliage:big_bush",
				"sizeable_foliage:big_bush_part",
				"sizeable_foliage:big_sweet_berry_bush",
				"sizeable_foliage:big_rose_bush",
				"sizeable_foliage:big_lilac_bush",
				"sizeable_foliage:big_peony_bush",
				"sizeable_foliage:big_crimson_roots",
				"sizeable_foliage:big_warped_roots"
		);
		// Vibrant Journeys
		add(Group.GENERAL,
				"projectvibrantjourneys:blue_wildflowers",
				"projectvibrantjourneys:mixed_wildflowers",
				"projectvibrantjourneys:orange_wildflowers",
				"projectvibrantjourneys:purple_wildflowers",
				"projectvibrantjourneys:white_wildflowers",
				"projectvibrantjourneys:yellow_wildflowers"
		);
		// Immersive Weathering: its leaf piles lie on the ground in layers and wave without Sway
		add(Group.GENERAL,
				"immersive_weathering:acacia_leaf_pile",
				"immersive_weathering:azalea_leaf_pile",
				"immersive_weathering:birch_leaf_pile",
				"immersive_weathering:cherry_leaf_pile",
				"immersive_weathering:dark_oak_leaf_pile",
				"immersive_weathering:flowering_azalea_leaf_pile",
				"immersive_weathering:jungle_leaf_pile",
				"immersive_weathering:mangrove_leaf_pile",
				"immersive_weathering:oak_leaf_pile",
				"immersive_weathering:spruce_leaf_pile",
				"immersive_weathering:azalea_flower_pile"
		);
		// Bountiful Fares
		add(Group.GENERAL,
				"bountifulfares:chamomile_flowers"
		);
		// Regions Unexplored
		add(Group.GENERAL,
				"regions_unexplored:clover",
				"regions_unexplored:orange_coneflower",
				"regions_unexplored:purple_coneflower"
		);
		// Hybrid Aquatic: plants floating on the water.
		add(Group.GENERAL,
				"hybrid_aquatic:water_hyacinth",
				"hybrid_aquatic:water_lettuce",
				"hybrid_aquatic:floating_sargassum"
		);
		// Oh The Biomes We've Gone
		add(Group.GENERAL,
				"biomeswevegone:white_sakura_petals",
				"biomeswevegone:yellow_sakura_petals",
				"biomeswevegone:flower_patch",
				"biomeswevegone:clover_patch",
				"biomeswevegone:flowering_indigo_jacaranda_bush",
				"biomeswevegone:flowering_jacaranda_bush",
				"biomeswevegone:jacaranda_bush",
				"biomeswevegone:indigo_jacaranda_bush",
				"biomeswevegone:hydrangea_hedge"
		);
		// Nature's Spirit: plants floating on the water.
		add(Group.GENERAL,
				"natures_spirit:azolla",
				"natures_spirit:helvola",
				"natures_spirit:lotus_flower"
		);
		// Cobblemon
		add(Group.GENERAL,
				"cobblemon:pomohana"
		);
	}

	// ==================================================================
	// Group: LEAVES -- a tree's leaves
	// ==================================================================

	private static void leaves() {
		// Vanilla and mods come in through #minecraft:leaves, in the tags below. Name a mod's leaves here only if it
		// does not add them to that tag.
		add(Group.LEAVES,
				// Bountiful Fares: a palm's fronds, on top of its crown and on its sides, reach out over the blocks
				// around it
				"bountifulfares:palm_frond",
				"bountifulfares:wall_palm_frond",
				// Neapolitan: a banana plant's fronds, on top of its stalk and on its sides
				"neapolitan:banana_frond"
		);
	}

	// ==================================================================
	// Follow the leaves -- blocks that hang on leaves, like vines
	// ==================================================================
	// Block by block: with leaves behind it a block moves exactly as they do, with anything else solid behind it it stands
	// still, and below both the strand hangs free, straight as a strip of cloth, in calm weather and in the weather's wind.
	// Only the part hanging free is pushed. See GpuFoliageRenderer's SwayAnchor.hangVine.

	private static void followLeaves() {
		// Vanilla
		follow(
				"minecraft:vine"
		);
		// Biomes O' Plenty
		follow(
				"biomesoplenty:willow_vine"
		);
		// No Man's Land: a sheared vine's tip, which hangs at the bottom of a vine strand.
		follow(
				"nomansland:cut_vine"
		);
		// Regions Unexplored: flowers growing on the faces of its magnolia leaves, and hyacinth flowers on cave walls.
		follow(
				"regions_unexplored:blue_magnolia_flowers",
				"regions_unexplored:pink_magnolia_flowers",
				"regions_unexplored:white_magnolia_flowers",
				"regions_unexplored:hyacinth_flowers"
		);
		// Oh The Biomes We've Gone: vines climbing walls, blossoms under witch hazel leaves and roots under spirit trees.
		follow(
				"biomeswevegone:poison_ivy",
				"biomeswevegone:skyris_vine",
				"biomeswevegone:witch_hazel_blossom",
				"biomeswevegone:spirit_roots"
		);
	}

	// ==================================================================
	// Rest on the leaves -- thin layers lying on top of leaves, like snow or a carpet
	// ==================================================================
	// Only on top of a leaf, and only while waving leaves is on: they then move exactly as the leaf under them, all
	// over, so they never part from it. Anywhere else -- on the ground, on a roof -- they stay with the chunk mesh as
	// they always have, or wave as their group says (a leaf pile). They are found by their kind rather than named, so
	// every mod's carpets and layers come in: see isLayer. Leaves and what follows them are left out, having rules of
	// their own.

	private static void restOnLeaves() {
		for (Block block : BuiltInRegistries.BLOCK) {
			if (BLOCKS.get(block) != Group.LEAVES && !FOLLOWERS.contains(block) && isLayer(block)) {
				RESTING.add(block);
			}
		}
	}

	/** How tall a layer may stand at most, in blocks: snow's single layer; a carpet is half of it. */
	private static final double LAYER_HEIGHT = 2.0 / 16.0;
	/** How far a shape's bounds may be off a whole block's and still count as reaching its edge. */
	private static final double EDGE = 1.0E-4;

	/**
	 * Whether a block is a layer lying over the block under it: snow, a carpet, anything piled in layers (a leaf pile),
	 * or a block whose shape covers the whole of the block under it no higher than a layer of snow. Rails lie as flat,
	 * and are left out.
	 */
	private static boolean isLayer(Block block) {
		if (block instanceof SnowLayerBlock || block instanceof CarpetBlock) {
			return true;
		}
		if (block instanceof BaseRailBlock) {
			return false;
		}
		for (Property<?> property : block.getStateDefinition().getProperties()) {
			if (property.getName().equals("layers")) {
				return true;
			}
		}
		try {
			VoxelShape shape = block.defaultBlockState().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty()) {
				return false;
			}
			AABB bounds = shape.bounds();
			return bounds.minX < EDGE && bounds.minZ < EDGE && bounds.maxX > 1.0 - EDGE && bounds.maxZ > 1.0 - EDGE
					&& bounds.minY < EDGE && bounds.maxY < LAYER_HEIGHT + EDGE;
		} catch (RuntimeException e) {
			// A block whose shape needs a world around it to be worked out is no layer this can tell.
			return false;
		}
	}

	// ==================================================================
	// Tags -- every block a tag names, from Minecraft and from each mod
	// ==================================================================

	private static void tags() {
		tag(Group.LEAVES,
				"minecraft:leaves"
		);
	}

	// ------------------------------------------------------------------
	// Helpers. Every lookup is optional; a block named twice keeps its first group.
	// ------------------------------------------------------------------

	private static void add(Group group, String... ids) {
		for (String id : ids) {
			//? >=1.21.11 {
			Identifier key = Identifier.tryParse(id);
			//?} else {
			/*ResourceLocation key = ResourceLocation.tryParse(id);
			*///?}
			if (key != null) {
				BuiltInRegistries.BLOCK.getOptional(key).ifPresent(block -> BLOCKS.putIfAbsent(block, group));
			}
		}
	}

	private static void follow(String... ids) {
		for (String id : ids) {
			//? >=1.21.11 {
			Identifier key = Identifier.tryParse(id);
			//?} else {
			/*ResourceLocation key = ResourceLocation.tryParse(id);
			*///?}
			if (key != null) {
				BuiltInRegistries.BLOCK.getOptional(key).ifPresent(FOLLOWERS::add);
			}
		}
	}

	/**
	 * Adds every block the tags name. The world's tags only arrive with the world, long after the models are baked, so
	 * the tag files are read where they come from instead: Minecraft's own and every mod's, each adding to the others.
	 */
	private static void tag(Group group, String... tags) {
		for (String tag : tags) {
			List<String> ids = new ArrayList<>();
			readTag(tag, ids, new HashSet<>());
			add(group, ids.toArray(String[]::new));
		}
	}

	/** Gathers the blocks a tag names, following the tags it names in turn. */
	private static void readTag(String tag, List<String> ids, Set<String> seen) {
		if (!seen.add(tag)) {
			return;
		}
		int colon = tag.indexOf(':');
		String namespace = colon < 0 ? "minecraft" : tag.substring(0, colon);
		String path = colon < 0 ? tag : tag.substring(colon + 1);
		//? >=1.21.1 {
		String file = "data/" + namespace + "/tags/block/" + path + ".json";
		//?} else {
		/*String file = "data/" + namespace + "/tags/blocks/" + path + ".json";
		*///?}
		try {
			for (byte[] source : ModTemplate.xplat().readAll(file)) {
				try (Reader reader = new InputStreamReader(new java.io.ByteArrayInputStream(source), StandardCharsets.UTF_8)) {
					JsonElement values = JsonParser.parseReader(reader).getAsJsonObject().get("values");
					if (values == null) {
						continue;
					}
					for (JsonElement value : values.getAsJsonArray()) {
						String entry = value.isJsonObject()
								? ((JsonObject) value).get("id").getAsString() : value.getAsString();
						if (entry.startsWith("#")) {
							readTag(entry.substring(1), ids, seen);
						} else {
							ids.add(entry);
						}
					}
				}
			}
		} catch (Exception e) {
			ModTemplate.LOGGER.warn("Could not read the block tag {} for the waving whitelist", tag, e);
		}
	}
}
