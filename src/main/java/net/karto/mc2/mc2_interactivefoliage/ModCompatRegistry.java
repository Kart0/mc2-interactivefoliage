package net.karto.mc2.mc2_interactivefoliage;

import com.github.razorplay01.sway.api.SwayAPI;
import com.github.razorplay01.sway.client.behavior.BuiltinBehaviors;
import com.github.razorplay01.sway.client.behavior.multiblock.HangingVineMultiblockBehavior;
import com.github.razorplay01.sway.client.behavior.multiblock.SugarCaneMultiblockBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources./*? >= 1.21.11 {*/ Identifier /*?} else {*/ /*ResourceLocation *//*?} */;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Optional compatibility registrations for third-party mods.
 * Every block is looked up by id and silently skipped when the mod is not present.
 */
public class ModCompatRegistry {
	private static final List<Block> REGISTERED = new ArrayList<>();

	private static boolean initialized;
	/** Whether Snow! Real Magic's snow blocks were found and handed to Sway; see registerLate. */
	private static boolean snowRealMagicRegistered;
	private static int found;
	private static int missing;

	private ModCompatRegistry() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		found = 0;
		missing = 0;
		REGISTERED.clear();

		registerBiomesOPlenty();
		registerFarmersDelight();
		registerSereneShrubbery();
		registerNoMansLand();
		registerSweetysGarden();
		registerSizeableFoliage();
		registerVibrantJourneys();
		registerCulturalDelights();
		registerImmersiveWeathering();
		registerHearthAndHarvest();
		registerBountifulFares();
		registerNeapolitan();
		registerRegionsUnexplored();
		registerHybridAquatic();
		registerExtraDelight();
		registerBiomesWeveGone();
		registerNaturesSpirit();
		registerCobblemon();
		registerExtraVanilla();
		registerSnowRealMagic();

		ModTemplate.LOGGER.info("Foliage compat: {} blocks registered, {} not present", found, missing);
	}

	/**
	 * Registers what was not there yet when {@link #initialize()} ran. On Fabric mods start in no promised order, and
	 * Snow! Real Magic's blocks are registered by Kiwi as it starts: in a run where that came after this mod, its snow
	 * was never handed to Sway, and the plants inside it were neither pushed nor shook their snow off. Called as the
	 * models load, which is after every mod has started. Does nothing once the blocks were found.
	 */
	public static synchronized void registerLate() {
		if (!initialized || snowRealMagicRegistered || !ModTemplate.xplat().isModLoaded("snowrealmagic")) {
			return;
		}
		registerSnowRealMagic();
		if (snowRealMagicRegistered) {
			ModTemplate.LOGGER.info("Foliage compat: Snow! Real Magic's snow registered once its blocks were");
		}
	}

	/**
	 * Blocks that were actually found and handed to Sway, in registration order.
	 * <p>
	 * Only meaningful once {@link #initialize()} has run.
	 */
	public static List<Block> registeredBlocks() {
		return Collections.unmodifiableList(REGISTERED);
	}

	// ------------------------------------------------------------------
	// Biomes O' Plenty
	// ------------------------------------------------------------------

	private static void registerBiomesOPlenty() {
		registerPlant(
				"biomesoplenty:dune_grass",
				"biomesoplenty:desert_grass",
				"biomesoplenty:dead_grass",
				"biomesoplenty:tundra_shrub",
				"biomesoplenty:bush",
				"biomesoplenty:barley",
				"biomesoplenty:enderphyte",
				"biomesoplenty:tiny_cactus",
				"biomesoplenty:yellow_maple_sapling",
				"biomesoplenty:orange_maple_sapling",
				"biomesoplenty:red_maple_sapling",
				"biomesoplenty:pine_sapling",
				"biomesoplenty:fir_sapling",
				"biomesoplenty:origin_oak_sapling",
				"biomesoplenty:origin_sapling",
				"biomesoplenty:snowblossom_sapling",
				"biomesoplenty:cypress_sapling",
				"biomesoplenty:flowering_oak_sapling",
				"biomesoplenty:empyreal_sapling",
				"biomesoplenty:hellbark_sapling",
				"biomesoplenty:magic_sapling",
				"biomesoplenty:violet",
				"biomesoplenty:lavender",
				"biomesoplenty:umbran_sapling",
				"biomesoplenty:palm_sapling",
				"biomesoplenty:jacaranda_sapling",
				"biomesoplenty:mahogany_sapling",
				"biomesoplenty:redwood_sapling",
				"biomesoplenty:flower_bud",
				"biomesoplenty:toadstool",
				"biomesoplenty:white_lavender",
				"biomesoplenty:orange_cosmos",
				"biomesoplenty:pink_daffodil",
				"biomesoplenty:pink_hibiscus",
				"biomesoplenty:origin_dandelion",
				"biomesoplenty:willow_sapling",
				"biomesoplenty:dead_sapling",
				"biomesoplenty:marigold",
				"biomesoplenty:origin_rose",
				"biomesoplenty:glowshroom",
				"biomesoplenty:brimstone_bud",
				"biomesoplenty:endbloom",
				"biomesoplenty:blackstone_bulb",
				"biomesoplenty:blackstone_spines",
				"biomesoplenty:glowflower",
				"biomesoplenty:wilted_lily",
				"biomesoplenty:burning_blossom",
				"biomesoplenty:sprout",
				"biomesoplenty:hair"
		);

		registerPlant(
				"biomesoplenty:sea_oats",
				"biomesoplenty:cattail",
				"biomesoplenty:reed",
				"biomesoplenty:watergrass",
				"biomesoplenty:goldenrod",
				"biomesoplenty:tall_white_lavender",
				"biomesoplenty:blue_hydrangea",
				"biomesoplenty:tall_lavender",
				"biomesoplenty:icy_iris",
				"biomesoplenty:brimstone_cluster"
		);

		// Same model-name problem as the cobwebs below, for eyebulb's closed state
		// (eyebulb_bottom_closed / eyebulb_top_closed).
		registerPlant(
				"biomesoplenty:eyebulb"
		);

		registerStackable(
				"biomesoplenty:lumaloop",
				"biomesoplenty:lumaloop_plant",
				"biomesoplenty:high_grass",
				"biomesoplenty:high_grass_plant"
		);

		registerHanging(
				"biomesoplenty:spanish_moss",
				"biomesoplenty:spanish_moss_plant",
				"biomesoplenty:willow_vine",
				"biomesoplenty:glowworm_silk",
				"biomesoplenty:glowworm_silk_strand"
		);

		// Cobwebs and tendons use blockstates that pick one of several models at random per
		// position. Up to and including Fabric 1.21.1, Sway identifies a model's block by parsing
		// the model file path, so a variant whose file name carries an extra suffix (_broken,
		// _single, _alt) is never wrapped by Sway, and with the CPU renderer a strand animates in
		// pieces. The GPU renderer finds the block from the block state rather than the file
		// name, so there every variant moves; they are registered everywhere for it.
		registerHanging(
				"biomesoplenty:flesh_tendons",
				"biomesoplenty:flesh_tendons_strand",
				"biomesoplenty:hanging_cobweb",
				"biomesoplenty:hanging_cobweb_strand"
		);
	}

	// ------------------------------------------------------------------
	// Farmer's Delight
	// ------------------------------------------------------------------

	private static void registerFarmersDelight() {
		registerPlant(
				"farmersdelight:sandy_shrub",
				"farmersdelight:wild_cabbages",
				"farmersdelight:wild_onions",
				"farmersdelight:wild_tomatoes",
				"farmersdelight:wild_carrots",
				"farmersdelight:wild_potatoes",
				"farmersdelight:wild_beetroots",
				"farmersdelight:onions",
				"farmersdelight:budding_tomatoes",
				"farmersdelight:cabbages",
				"farmersdelight:brown_mushroom_colony",
				"farmersdelight:red_mushroom_colony"
		);

		registerPlant(
				"farmersdelight:wild_rice"
		);

		// Budding tomatoes grow into tomatoes, which climb a rope above them (on newer versions a block of its own): the climb bends with the plant as one stalk.
		registerStackable(
				"farmersdelight:rice",
				"farmersdelight:rice_panicles",
				"farmersdelight:tomatoes",
				"farmersdelight:tomatoes_on_rope"
		);
	}

	// ------------------------------------------------------------------
	// Serene Shrubbery
	// ------------------------------------------------------------------

	private static void registerSereneShrubbery() {
		registerPlant(
				"serene_shrubbery:red_pansies",
				"serene_shrubbery:white_pansies",
				"serene_shrubbery:yellow_pansies",
				"serene_shrubbery:orange_pansies",
				"serene_shrubbery:pink_pansies",
				"serene_shrubbery:purple_pansies",
				"serene_shrubbery:blue_frost_pansies",
				"serene_shrubbery:panola_pink_pansies",
				"serene_shrubbery:sunrise_pansies",
				"serene_shrubbery:halloween_pansies",
				"serene_shrubbery:hydrangea",
				"serene_shrubbery:pink_hydrangea",
				"serene_shrubbery:purple_hydrangea",
				"serene_shrubbery:red_hydrangea",
				"serene_shrubbery:white_hydrangea",
				"serene_shrubbery:halloween_hydrangea",
				"serene_shrubbery:green_hydrangea",
				"serene_shrubbery:butterfly_bush",
				"serene_shrubbery:white_butterfly_bush",
				"serene_shrubbery:pink_butterfly_bush",
				"serene_shrubbery:indigo_butterfly_bush",
				"serene_shrubbery:twinflower",
				"serene_shrubbery:blanketflower"
		);

		registerPlant(
				"serene_shrubbery:manhattan_lights_lupine",
				"serene_shrubbery:sky_blue_lupine",
				"serene_shrubbery:golden_lupine",
				"serene_shrubbery:purple_lupine",
				"serene_shrubbery:lupine_white",
				"serene_shrubbery:purple_foxglove",
				"serene_shrubbery:sunset_foxglove",
				"serene_shrubbery:peach_foxglove",
				"serene_shrubbery:halloween_foxglove",
				"serene_shrubbery:candy_mountain_foxglove",
				"serene_shrubbery:lavender_foxglove",
				"serene_shrubbery:lupine_pink",
				"serene_shrubbery:white_foxglove",
				"serene_shrubbery:fireweed"
		);
	}

	// ------------------------------------------------------------------
	// No Man's Land
	// ------------------------------------------------------------------

	private static void registerNoMansLand() {
		registerPlant(
				"nomansland:field_mushroom",
				"nomansland:frosted_grass",
				"nomansland:grass_sprouts",
				"nomansland:oat_grass",
				"nomansland:short_beachgrass",
				"nomansland:tall_beachgrass",
				"nomansland:dried_grass",
				"nomansland:fiddlehead",
				"nomansland:mycelium_sprouts",
				"nomansland:cave_weeds",
				"nomansland:mycelium_growths",
				"nomansland:yellow_birch_sapling",
				"nomansland:automnal_oak_sapling",
				"nomansland:pale_cherry_sapling",
				"nomansland:aconite",
				"nomansland:starflower",
				"nomansland:thistle",
				"nomansland:blue_lupine",
				"nomansland:red_lupine",
				"nomansland:yellow_lupine",
				"nomansland:pink_lupine",
				"nomansland:autumn_crocus",
				"nomansland:wild_mint",
				"nomansland:pickleweed",
				"nomansland:barrel_cactus",
				"nomansland:lavender_bush",
				"nomansland:succulent",
				"nomansland:pine_sapling",
				"nomansland:maple_sapling",
				"nomansland:red_maple_sapling",
				"nomansland:walnut_sapling",
				"nomansland:willow_sapling",
				"nomansland:field_mushroom_colony"
		);

		registerPlant(
				"nomansland:cattail",
				"nomansland:reeds"
		);

		registerHanging(
				"nomansland:beard_moss",
				// The tip a vine keeps once sheared, a block of its own: it hangs from the vine above as part of it.
				"nomansland:cut_vine"
		);
	}

	// ------------------------------------------------------------------
	// Sweety's Garden
	// ------------------------------------------------------------------

	private static void registerSweetysGarden() {
		registerPlant(
				"sweety_garden:baileya",
				"sweety_garden:bloody_dogwood",
				"sweety_garden:busy_lizzie",
				"sweety_garden:cyan_poppy",
				"sweety_garden:edelweiss",
				"sweety_garden:heather",
				"sweety_garden:pontederia",
				"sweety_garden:shaggy_purslane",
				"sweety_garden:snowdrop",
				"sweety_garden:drimia",
				"sweety_garden:pampas"
		);
		// Its petal-like ground covers wave without Sway, as vanilla's pink petals do: see WavingWhitelist. Its passion
		// flower is left alone: flat panes against a wall, as glow lichen is.
	}

	// ------------------------------------------------------------------
	// Sizeable Foliage
	// ------------------------------------------------------------------

	private static void registerSizeableFoliage() {
		registerPlant(
				"sizeable_foliage:very_short_grass",
				"sizeable_foliage:torchflower_bush"
		);
		// Three blocks tall, each part a block of the same id: they bend as one stalk, as rice does.
		registerStackable(
				"sizeable_foliage:very_tall_grass",
				"sizeable_foliage:very_large_fern",
				"sizeable_foliage:fern_wall"
		);
		// Its big bushes only wave, without Sway: one block draws the whole bush and the blocks around it are empty, so
		// only a quarter of it could be pushed. See WavingWhitelist.
	}

	// ------------------------------------------------------------------
	// Vibrant Journeys
	// ------------------------------------------------------------------

	private static void registerVibrantJourneys() {
		registerPlant(
				"projectvibrantjourneys:short_grass",
				"projectvibrantjourneys:beach_grass",
				"projectvibrantjourneys:sandy_sprouts",
				"projectvibrantjourneys:prickly_bush",
				"projectvibrantjourneys:small_cactus",
				"projectvibrantjourneys:crimson_nettle",
				"projectvibrantjourneys:warped_nettle",
				"projectvibrantjourneys:glowcap",
				"projectvibrantjourneys:pink_lotus",
				"projectvibrantjourneys:cattail",
				"projectvibrantjourneys:reeds",
				"projectvibrantjourneys:sea_oats",
				"projectvibrantjourneys:watergrass"
		);
		// A cane of the nether that grows up in a column, as sugar cane does.
		registerStackable(
				"projectvibrantjourneys:cindercane"
		);
		registerHanging(
				"projectvibrantjourneys:pink_vines",
				"projectvibrantjourneys:pink_vines_plant"
		);
		// Its wildflowers wave without Sway, as vanilla's do: see WavingWhitelist. Its fallen leaves lie flat as vanilla's
		// leaf litter does, and its fungi grow on bark, so both are left alone.
	}

	// ------------------------------------------------------------------
	// Cultural Delights
	// ------------------------------------------------------------------

	private static void registerCulturalDelights() {
		registerPlant(
				"culturaldelights:wild_beans",
				"culturaldelights:wild_corn",
				"culturaldelights:wild_cucumbers",
				"culturaldelights:wild_eggplants",
				"culturaldelights:mint",
				"culturaldelights:agave",
				"culturaldelights:avocado_sapling",
				"culturaldelights:lemon_sapling",
				"culturaldelights:cucumbers",
				"culturaldelights:eggplants",
				"culturaldelights:white_eggplants",
				"culturaldelights:budding_beans"
		);
		// Corn grows up to three blocks of the same id, bottom, middle and top. Budding beans grow into beans, which climb
		// a rope or a stick above them as other blocks: the climb bends with the plant under it as one stalk.
		registerStackable(
				"culturaldelights:corn",
				"culturaldelights:beans",
				"culturaldelights:rope_beans",
				"culturaldelights:stick_beans"
		);
		// Its beanstalk is a block to build and stand on, and its leaves come in through #minecraft:leaves.
	}

	// ------------------------------------------------------------------
	// Immersive Weathering
	// ------------------------------------------------------------------

	private static void registerImmersiveWeathering() {
		registerPlant(
				"immersive_weathering:dune_grass",
				"immersive_weathering:frosty_grass",
				"immersive_weathering:frosty_fern",
				"immersive_weathering:weeds"
		);
		// Its leaf piles only wave, without Sway: see WavingWhitelist. Its ivy, moss and wall roots cling to walls flat as
		// glow lichen does, so they are left alone.
	}

	// ------------------------------------------------------------------
	// Hearth & Harvest
	// ------------------------------------------------------------------

	private static void registerHearthAndHarvest() {
		registerPlant(
				"hearthandharvest:blue_mum",
				"hearthandharvest:light_blue_mum",
				"hearthandharvest:orange_mum",
				"hearthandharvest:pink_mum",
				"hearthandharvest:purple_mum",
				"hearthandharvest:red_mum",
				"hearthandharvest:white_mum",
				"hearthandharvest:yellow_mum",
				"hearthandharvest:wild_cotton",
				"hearthandharvest:wild_green_grapes",
				"hearthandharvest:wild_hops",
				"hearthandharvest:wild_peanuts",
				"hearthandharvest:wild_red_grapes",
				"hearthandharvest:blueberry_bush",
				"hearthandharvest:raspberry_bush",
				"hearthandharvest:cotton",
				"hearthandharvest:peanuts"
		);
		// Its corn grows up to three blocks of the same id, bottom, middle and top.
		registerStackable(
				"hearthandharvest:corn_stalk"
		);
		// Its grapes and hops grow on a trellis, a wooden frame joined to the trellises beside it, which would bend with
		// them, so they are left alone.
	}

	// ------------------------------------------------------------------
	// Bountiful Fares
	// ------------------------------------------------------------------

	private static void registerBountifulFares() {
		registerPlant(
				"bountifulfares:wild_wheat",
				"bountifulfares:wild_carrots",
				"bountifulfares:wild_potatoes",
				"bountifulfares:wild_beetroots",
				"bountifulfares:wild_leeks",
				"bountifulfares:wild_maize",
				"bountifulfares:honeysuckle",
				"bountifulfares:violet_bellflower",
				"bountifulfares:tea_shrub",
				"bountifulfares:prismarine_blossom",
				"bountifulfares:spongekin_sprout",
				"bountifulfares:spongekin_stem",
				"bountifulfares:scorchkin_stem",
				"bountifulfares:leeks",
				"bountifulfares:hoary_apple_sapling_crop",
				"bountifulfares:apple_sapling",
				"bountifulfares:golden_apple_sapling",
				"bountifulfares:hoary_apple_sapling",
				"bountifulfares:lemon_sapling",
				"bountifulfares:orange_sapling",
				"bountifulfares:plum_sapling",
				"bountifulfares:walnut_sapling",
				"bountifulfares:palm_sapling"
		);
		// Its maize grows two blocks of the same id, a lower and an upper half.
		registerStackable(
				"bountifulfares:maize_crop"
		);
		// Its fruit hangs under the leaves, and sways with them.
		registerHanging(
				"bountifulfares:hanging_apple",
				"bountifulfares:hanging_golden_apple",
				"bountifulfares:hanging_withered_golden_apple",
				"bountifulfares:hanging_hoary_apple",
				"bountifulfares:hanging_lemon",
				"bountifulfares:hanging_orange",
				"bountifulfares:hanging_plum",
				"bountifulfares:hanging_walnuts"
		);
		// Its chamomile waves without Sway, as vanilla's wildflowers do, and its palm fronds wave as leaves: see
		// WavingWhitelist. Its leaves come in through #minecraft:leaves, and its wild vines lie flat against a wall.
	}

	// ------------------------------------------------------------------
	// Neapolitan
	// ------------------------------------------------------------------

	private static void registerNeapolitan() {
		registerPlant(
				"neapolitan:strawberry_bush",
				"neapolitan:mint",
				"neapolitan:adzuki_sprouts"
		);
		// Its vanilla vine grows any way, a block for its tip and another for the rest: up from the ground it bends as a
		// stalk, down from leaves it hangs, and out of a wall it stands still.
		registerByFacing(
				"neapolitan:vanilla_vine",
				"neapolitan:vanilla_vine_plant"
		);
		// Its banana fronds wave as leaves: see WavingWhitelist. Its beanstalk is a block to build and climb.
	}

	// ------------------------------------------------------------------
	// Regions Unexplored
	// ------------------------------------------------------------------

	private static void registerRegionsUnexplored() {
		registerPlant(
				"regions_unexplored:alpha_dandelion",
				"regions_unexplored:alpha_rose",
				"regions_unexplored:aster",
				"regions_unexplored:bleeding_heart",
				"regions_unexplored:daisy",
				"regions_unexplored:dorcel",
				"regions_unexplored:felicia_daisy",
				"regions_unexplored:fireweed",
				"regions_unexplored:hibiscus",
				"regions_unexplored:hyssop",
				"regions_unexplored:cave_hyssop",
				"regions_unexplored:mallow",
				"regions_unexplored:poppy_bush",
				"regions_unexplored:salmon_poppy",
				"regions_unexplored:salmon_poppy_bush",
				"regions_unexplored:tsubaki",
				"regions_unexplored:waratah",
				"regions_unexplored:white_trillium",
				"regions_unexplored:wilting_trillium",
				"regions_unexplored:black_snowbelle",
				"regions_unexplored:blue_snowbelle",
				"regions_unexplored:brown_snowbelle",
				"regions_unexplored:cyan_snowbelle",
				"regions_unexplored:gray_snowbelle",
				"regions_unexplored:green_snowbelle",
				"regions_unexplored:light_blue_snowbelle",
				"regions_unexplored:light_gray_snowbelle",
				"regions_unexplored:lime_snowbelle",
				"regions_unexplored:magenta_snowbelle",
				"regions_unexplored:orange_snowbelle",
				"regions_unexplored:pink_snowbelle",
				"regions_unexplored:purple_snowbelle",
				"regions_unexplored:red_snowbelle",
				"regions_unexplored:white_snowbelle",
				"regions_unexplored:yellow_snowbelle",
				"regions_unexplored:blue_lupine",
				"regions_unexplored:pink_lupine",
				"regions_unexplored:purple_lupine",
				"regions_unexplored:red_lupine",
				"regions_unexplored:yellow_lupine",
				"regions_unexplored:ashen_grass",
				"regions_unexplored:frozen_grass",
				"regions_unexplored:short_dead_grass",
				"regions_unexplored:tall_dead_grass",
				"regions_unexplored:short_sandy_grass",
				"regions_unexplored:short_red_sandy_grass",
				"regions_unexplored:bladed_grass",
				"regions_unexplored:grass_sprouts",
				"regions_unexplored:mycotoxic_grass",
				"regions_unexplored:prismoss_sprout",
				"regions_unexplored:mycotoxic_mushrooms",
				"regions_unexplored:barrel_cactus",
				"regions_unexplored:saguaro_cactus_flower",
				"regions_unexplored:salmonberry_bush",
				"regions_unexplored:blue_bioshroom",
				"regions_unexplored:green_bioshroom",
				"regions_unexplored:pink_bioshroom",
				"regions_unexplored:yellow_bioshroom",
				"regions_unexplored:cobalt_earlight",
				"regions_unexplored:cobalt_roots",
				"regions_unexplored:brimsprout",
				"regions_unexplored:glistering_bloom",
				"regions_unexplored:glistering_sprout",
				"regions_unexplored:duckweed",
				"regions_unexplored:flowering_lily_pad"
		);
		registerPlant(
				"regions_unexplored:alpha_sapling",
				"regions_unexplored:apple_oak_sapling",
				"regions_unexplored:ashen_sapling",
				"regions_unexplored:bamboo_sapling",
				"regions_unexplored:baobab_sapling",
				"regions_unexplored:blackwood_sapling",
				"regions_unexplored:blue_magnolia_sapling",
				"regions_unexplored:brimwood_sapling",
				"regions_unexplored:cobalt_sapling",
				"regions_unexplored:cypress_sapling",
				"regions_unexplored:dead_pine_sapling",
				"regions_unexplored:dead_sapling",
				"regions_unexplored:eucalyptus_sapling",
				"regions_unexplored:flowering_sapling",
				"regions_unexplored:golden_larch_sapling",
				"regions_unexplored:joshua_sapling",
				"regions_unexplored:kapok_sapling",
				"regions_unexplored:larch_sapling",
				"regions_unexplored:lavender_wisteria_sapling",
				"regions_unexplored:magnolia_sapling",
				"regions_unexplored:maple_sapling",
				"regions_unexplored:orange_maple_sapling",
				"regions_unexplored:palm_sapling",
				"regions_unexplored:pine_sapling",
				"regions_unexplored:pink_magnolia_sapling",
				"regions_unexplored:red_maple_sapling",
				"regions_unexplored:redwood_sapling",
				"regions_unexplored:salmon_wisteria_sapling",
				"regions_unexplored:silver_birch_sapling",
				"regions_unexplored:sky_wisteria_sapling",
				"regions_unexplored:small_oak_sapling",
				"regions_unexplored:socotra_sapling",
				"regions_unexplored:white_magnolia_sapling",
				"regions_unexplored:willow_sapling"
		);
		// Its shrubs and tall plants are two halves of one block, as tall grass is.
		registerPlant(
				"regions_unexplored:acacia_shrub",
				"regions_unexplored:ashen_shrub",
				"regions_unexplored:baobab_shrub",
				"regions_unexplored:birch_shrub",
				"regions_unexplored:blackwood_shrub",
				"regions_unexplored:blue_magnolia_shrub",
				"regions_unexplored:brimwood_shrub",
				"regions_unexplored:cherry_shrub",
				"regions_unexplored:cypress_shrub",
				"regions_unexplored:dark_oak_shrub",
				"regions_unexplored:dead_pine_shrub",
				"regions_unexplored:dead_shrub",
				"regions_unexplored:eucalyptus_shrub",
				"regions_unexplored:flowering_shrub",
				"regions_unexplored:golden_larch_shrub",
				"regions_unexplored:joshua_shrub",
				"regions_unexplored:jungle_shrub",
				"regions_unexplored:kapok_shrub",
				"regions_unexplored:larch_shrub",
				"regions_unexplored:lavender_wisteria_shrub",
				"regions_unexplored:magnolia_shrub",
				"regions_unexplored:mangrove_shrub",
				"regions_unexplored:maple_shrub",
				"regions_unexplored:oak_shrub",
				"regions_unexplored:orange_maple_shrub",
				"regions_unexplored:palm_shrub",
				"regions_unexplored:pine_shrub",
				"regions_unexplored:pink_magnolia_shrub",
				"regions_unexplored:red_maple_shrub",
				"regions_unexplored:redwood_shrub",
				"regions_unexplored:salmon_wisteria_shrub",
				"regions_unexplored:silver_birch_shrub",
				"regions_unexplored:sky_wisteria_shrub",
				"regions_unexplored:socotra_shrub",
				"regions_unexplored:spruce_shrub",
				"regions_unexplored:white_magnolia_shrub",
				"regions_unexplored:willow_shrub"
		);
		registerPlant(
				"regions_unexplored:barley",
				"regions_unexplored:cattail",
				"regions_unexplored:corpse_flower",
				"regions_unexplored:day_lily",
				"regions_unexplored:dusktrap",
				"regions_unexplored:glister_bulb",
				"regions_unexplored:glister_spire",
				"regions_unexplored:meadow_sage",
				"regions_unexplored:mycotoxic_daisy",
				"regions_unexplored:elephant_ear",
				"regions_unexplored:tassel",
				"regions_unexplored:tall_sandy_grass",
				"regions_unexplored:tall_red_sandy_grass",
				"regions_unexplored:bladed_tall_grass",
				"regions_unexplored:windswept_grass",
				"regions_unexplored:tall_blue_bioshroom",
				"regions_unexplored:tall_green_bioshroom",
				"regions_unexplored:tall_pink_bioshroom",
				"regions_unexplored:tall_yellow_bioshroom",
				"regions_unexplored:tall_cobalt_earlight"
		);
		// Its moss, vines and earlights all grow down from what they hang on, a block for the tip and another for the rest.
		registerHanging(
				"regions_unexplored:spanish_moss",
				"regions_unexplored:spanish_moss_plant",
				"regions_unexplored:kapok_vines",
				"regions_unexplored:kapok_vines_plant",
				"regions_unexplored:dropleaf",
				"regions_unexplored:dropleaf_plant",
				"regions_unexplored:hanging_earlight",
				"regions_unexplored:hanging_earlight_plant",
				"regions_unexplored:glistering_ivy",
				"regions_unexplored:glistering_ivy_plant",
				"regions_unexplored:lavender_wisteria_vines",
				"regions_unexplored:salmon_wisteria_vines",
				"regions_unexplored:sky_wisteria_vines"
		);
		// Flowers growing on the faces of its magnolia leaves, and hyacinth flowers on cave walls: as vines, they move as
		// the leaves behind them do and stand still on stone; see WavingWhitelist.followLeaves.
		registerHanging(
				"regions_unexplored:blue_magnolia_flowers",
				"regions_unexplored:pink_magnolia_flowers",
				"regions_unexplored:white_magnolia_flowers",
				"regions_unexplored:hyacinth_flowers"
		);
		// Its coneflowers and clover wave without Sway: see WavingWhitelist. Its leaf litter lies flat and still, as
		// vanilla's does. Its leaves come in through #minecraft:leaves. Its branches and beards stick
		// out of trunks, and its giant lily pad spreads over four blocks of water, so they are left alone.
	}

	// ------------------------------------------------------------------
	// Hybrid Aquatic
	// ------------------------------------------------------------------

	private static void registerHybridAquatic() {
		// Its corals and coral fans, living, bleached and dead, as Sway does vanilla's.
		registerPlant(
				"hybrid_aquatic:bamboo_coral",
				"hybrid_aquatic:bamboo_coral_fan",
				"hybrid_aquatic:bleached_bamboo_coral",
				"hybrid_aquatic:bleached_bamboo_coral_fan",
				"hybrid_aquatic:bleached_brain_coral",
				"hybrid_aquatic:bleached_brain_coral_fan",
				"hybrid_aquatic:bleached_bubble_coral",
				"hybrid_aquatic:bleached_bubble_coral_fan",
				"hybrid_aquatic:bleached_button_coral",
				"hybrid_aquatic:bleached_button_coral_fan",
				"hybrid_aquatic:bleached_fire_coral",
				"hybrid_aquatic:bleached_fire_coral_fan",
				"hybrid_aquatic:bleached_horn_coral",
				"hybrid_aquatic:bleached_horn_coral_fan",
				"hybrid_aquatic:bleached_leaf_coral",
				"hybrid_aquatic:bleached_leaf_coral_fan",
				"hybrid_aquatic:bleached_lophelia_coral",
				"hybrid_aquatic:bleached_lophelia_coral_fan",
				"hybrid_aquatic:bleached_rose_coral",
				"hybrid_aquatic:bleached_rose_coral_fan",
				"hybrid_aquatic:bleached_sun_coral",
				"hybrid_aquatic:bleached_sun_coral_fan",
				"hybrid_aquatic:bleached_thorn_coral",
				"hybrid_aquatic:bleached_thorn_coral_fan",
				"hybrid_aquatic:bleached_tube_coral",
				"hybrid_aquatic:bleached_tube_coral_fan",
				"hybrid_aquatic:bleached_zigzag_coral",
				"hybrid_aquatic:bleached_zigzag_coral_fan",
				"hybrid_aquatic:button_coral",
				"hybrid_aquatic:button_coral_fan",
				"hybrid_aquatic:dead_bamboo_coral",
				"hybrid_aquatic:dead_bamboo_coral_fan",
				"hybrid_aquatic:dead_button_coral",
				"hybrid_aquatic:dead_button_coral_fan",
				"hybrid_aquatic:dead_leaf_coral",
				"hybrid_aquatic:dead_leaf_coral_fan",
				"hybrid_aquatic:dead_lophelia_coral",
				"hybrid_aquatic:dead_lophelia_coral_fan",
				"hybrid_aquatic:dead_rose_coral",
				"hybrid_aquatic:dead_rose_coral_fan",
				"hybrid_aquatic:dead_sun_coral",
				"hybrid_aquatic:dead_sun_coral_fan",
				"hybrid_aquatic:dead_thorn_coral",
				"hybrid_aquatic:dead_thorn_coral_fan",
				"hybrid_aquatic:dead_zigzag_coral",
				"hybrid_aquatic:dead_zigzag_coral_fan",
				"hybrid_aquatic:leaf_coral",
				"hybrid_aquatic:leaf_coral_fan",
				"hybrid_aquatic:lophelia_coral",
				"hybrid_aquatic:lophelia_coral_fan",
				"hybrid_aquatic:rose_coral",
				"hybrid_aquatic:rose_coral_fan",
				"hybrid_aquatic:sun_coral",
				"hybrid_aquatic:sun_coral_fan",
				"hybrid_aquatic:thorn_coral",
				"hybrid_aquatic:thorn_coral_fan",
				"hybrid_aquatic:zigzag_coral",
				"hybrid_aquatic:zigzag_coral_fan"
		);
		// Its algae, grasses, sponges and worms, as vanilla's seagrass.
		registerPlant(
				"hybrid_aquatic:dunegrass",
				"hybrid_aquatic:harp_sponge",
				"hybrid_aquatic:ping_pong_sponge",
				"hybrid_aquatic:red_algae",
				"hybrid_aquatic:short_red_algae",
				"hybrid_aquatic:sea_lettuce",
				"hybrid_aquatic:wild_mussels",
				"hybrid_aquatic:bone_worms",
				"hybrid_aquatic:tube_worm"
		);
		// Its tall plants are two halves of one block, as tall grass is.
		registerPlant(
				"hybrid_aquatic:cattail",
				"hybrid_aquatic:tall_dunegrass",
				"hybrid_aquatic:tall_red_algae",
				"hybrid_aquatic:tall_sea_lettuce"
		);
		// Its kelps grow up from the sea floor as vanilla's kelp does, a block for the tip and another for the rest.
		registerStackable(
				"hybrid_aquatic:bull_kelp",
				"hybrid_aquatic:bull_kelp_plant",
				"hybrid_aquatic:delesseria",
				"hybrid_aquatic:delesseria_plant",
				"hybrid_aquatic:sargassum",
				"hybrid_aquatic:sargassum_plant"
		);
		// Its water hyacinth, water lettuce and floating sargassum wave on the water without Sway: see WavingWhitelist.
		// Its jungle lily pad lies flat and still, and its coral fans on walls stand still, as vanilla's do. Its glass and
		// tube sponges are solid shapes, and its clams, mussel beds and giant clam are shells; its anemones are drawn by
		// their own animated renderer, and its plankton and marine snow are specks of light; so they are left alone.
	}

	// ------------------------------------------------------------------
	// ExtraDelight
	// ------------------------------------------------------------------

	private static void registerExtraDelight() {
		registerPlant(
				"extradelight:apple_sapling",
				"extradelight:cinnamon_sapling",
				"extradelight:grapefruit_sapling",
				"extradelight:hazelnut_sapling",
				"extradelight:lemon_sapling",
				"extradelight:lime_sapling",
				"extradelight:orange_sapling",
				"extradelight:wild_chili",
				"extradelight:wild_cucumber",
				"extradelight:wild_garlic",
				"extradelight:wild_ginger",
				"extradelight:wild_mallow_root",
				"extradelight:wild_peanut",
				"extradelight:wild_soybean",
				"extradelight:wild_strawberry"
		);
		// Its crops and bushes keep one id as they grow.
		registerPlant(
				"extradelight:chili_crop",
				"extradelight:cucumber_crop",
				"extradelight:garlic_crop",
				"extradelight:ginger_crop",
				"extradelight:mallow_root_crop",
				"extradelight:peanut_crop",
				"extradelight:soybean_crop",
				"extradelight:strawberry_crop",
				"extradelight:mint_crop",
				"extradelight:coffee_bush"
		);
		// Its corn grows two blocks tall, a block for the bottom and another for the top.
		registerStackable(
				"extradelight:corn_bottom",
				"extradelight:corn_top"
		);
		// Its fruit leaves come in through #minecraft:leaves. Its petal litter lies flat and still, as vanilla's leaf
		// litter does, and its wreaths and hanging bundles are decorations, so they are left alone.
	}

	// ------------------------------------------------------------------
	// Oh The Biomes We've Gone
	// ------------------------------------------------------------------

	private static void registerBiomesWeveGone() {
		registerPlant(
				"biomeswevegone:araucaria_sapling",
				"biomeswevegone:aspen_sapling",
				"biomeswevegone:baobab_sapling",
				"biomeswevegone:blue_enchanted_sapling",
				"biomeswevegone:blue_spruce_sapling",
				"biomeswevegone:brown_birch_sapling",
				"biomeswevegone:brown_oak_sapling",
				"biomeswevegone:brown_zelkova_sapling",
				"biomeswevegone:cika_sapling",
				"biomeswevegone:cypress_sapling",
				"biomeswevegone:ebony_sapling",
				"biomeswevegone:fir_sapling",
				"biomeswevegone:green_enchanted_sapling",
				"biomeswevegone:holly_sapling",
				"biomeswevegone:indigo_jacaranda_sapling",
				"biomeswevegone:ironwood_sapling",
				"biomeswevegone:jacaranda_sapling",
				"biomeswevegone:mahogany_sapling",
				"biomeswevegone:maple_sapling",
				"biomeswevegone:orange_birch_sapling",
				"biomeswevegone:orange_oak_sapling",
				"biomeswevegone:orange_spruce_sapling",
				"biomeswevegone:orchard_sapling",
				"biomeswevegone:palm_sapling",
				"biomeswevegone:palo_verde_sapling",
				"biomeswevegone:pine_sapling",
				"biomeswevegone:rainbow_eucalyptus_sapling",
				"biomeswevegone:red_birch_sapling",
				"biomeswevegone:red_maple_sapling",
				"biomeswevegone:red_oak_sapling",
				"biomeswevegone:red_spruce_sapling",
				"biomeswevegone:redwood_sapling",
				"biomeswevegone:silver_maple_sapling",
				"biomeswevegone:skyris_sapling",
				"biomeswevegone:spirit_sapling",
				"biomeswevegone:white_mangrove_sapling",
				"biomeswevegone:white_sakura_sapling",
				"biomeswevegone:willow_sapling",
				"biomeswevegone:witch_hazel_sapling",
				"biomeswevegone:yellow_birch_sapling",
				"biomeswevegone:yellow_sakura_sapling",
				"biomeswevegone:yellow_spruce_sapling",
				"biomeswevegone:yucca_sapling",
				"biomeswevegone:zelkova_sapling"
		);
		// Its flowers, grasses, bushes, cacti, mushrooms and crops.
		registerPlant(
				"biomeswevegone:allium_flower_bush",
				"biomeswevegone:aloe_vera",
				"biomeswevegone:alpine_bellflower",
				"biomeswevegone:amaranth",
				"biomeswevegone:angelica",
				"biomeswevegone:beach_grass",
				"biomeswevegone:begonia",
				"biomeswevegone:bistort",
				"biomeswevegone:black_rose",
				"biomeswevegone:blue_sage",
				"biomeswevegone:blueberry_bush",
				"biomeswevegone:california_poppy",
				"biomeswevegone:cattail_sprout",
				"biomeswevegone:crocus",
				"biomeswevegone:cyan_amaranth",
				"biomeswevegone:cyan_rose",
				"biomeswevegone:cyan_tulip",
				"biomeswevegone:daffodil",
				"biomeswevegone:fairy_slipper",
				"biomeswevegone:firecracker_flower_bush",
				"biomeswevegone:fluorescent_cattail_sprout",
				"biomeswevegone:golden_spined_cactus",
				"biomeswevegone:green_mushroom",
				"biomeswevegone:green_tulip",
				"biomeswevegone:guzmania",
				"biomeswevegone:horseweed",
				"biomeswevegone:hydrangea_bush",
				"biomeswevegone:incan_lily",
				"biomeswevegone:iris",
				"biomeswevegone:kovan_flower",
				"biomeswevegone:lazarus_bellflower",
				"biomeswevegone:lollipop_flower",
				"biomeswevegone:magenta_amaranth",
				"biomeswevegone:magenta_tulip",
				"biomeswevegone:mini_cactus",
				"biomeswevegone:oddion_crop",
				"biomeswevegone:orange_amaranth",
				"biomeswevegone:orange_daisy",
				"biomeswevegone:osiria_rose",
				"biomeswevegone:peach_leather_flower",
				"biomeswevegone:pink_allium",
				"biomeswevegone:pink_allium_flower_bush",
				"biomeswevegone:pink_anemone",
				"biomeswevegone:pink_daffodil",
				"biomeswevegone:prairie_grass",
				"biomeswevegone:prickly_pear_cactus",
				"biomeswevegone:protea_flower",
				"biomeswevegone:purple_amaranth",
				"biomeswevegone:purple_sage",
				"biomeswevegone:purple_tulip",
				"biomeswevegone:richea",
				"biomeswevegone:rose",
				"biomeswevegone:shrub",
				"biomeswevegone:silver_vase_flower",
				"biomeswevegone:snowdrops",
				"biomeswevegone:violet_leather_flower",
				"biomeswevegone:weeping_milkcap",
				"biomeswevegone:white_allium",
				"biomeswevegone:white_allium_flower_bush",
				"biomeswevegone:white_anemone",
				"biomeswevegone:white_puffball",
				"biomeswevegone:white_sage",
				"biomeswevegone:winter_cyclamen",
				"biomeswevegone:winter_rose",
				"biomeswevegone:winter_scilla",
				"biomeswevegone:winter_succulent",
				"biomeswevegone:wood_blewit",
				"biomeswevegone:yellow_daffodil",
				"biomeswevegone:yellow_tulip"
		);
		// Its tall flowers, grasses and cattails are two halves of one block, as tall grass is.
		registerPlant(
				"biomeswevegone:blooming_aloe_vera",
				"biomeswevegone:blue_rose_bush",
				"biomeswevegone:cattail",
				"biomeswevegone:cyan_pitcher_plant",
				"biomeswevegone:delphinium",
				"biomeswevegone:fluorescent_cattail",
				"biomeswevegone:foxglove",
				"biomeswevegone:japanese_orchid",
				"biomeswevegone:magenta_pitcher_plant",
				"biomeswevegone:tall_allium",
				"biomeswevegone:tall_beach_grass",
				"biomeswevegone:tall_pink_allium",
				"biomeswevegone:tall_prairie_grass",
				"biomeswevegone:tall_white_allium"
		);
		// Its glowcane grows up in a column, as sugar cane does.
		registerStackable(
				"biomeswevegone:blue_glowcane",
				"biomeswevegone:green_glowcane",
				"biomeswevegone:red_glowcane",
				"biomeswevegone:yellow_glowcane"
		);
		// Its fruit hangs under the leaves, its witch hazel blossoms under the witch hazel leaves and its spirit roots
		// under the spirit trees, and they sway with them.
		registerHanging(
				"biomeswevegone:apple_fruit",
				"biomeswevegone:baobab_fruit",
				"biomeswevegone:green_apple_fruit",
				"biomeswevegone:soul_fruit",
				"biomeswevegone:yucca_fruit",
				"biomeswevegone:witch_hazel_blossom",
				"biomeswevegone:spirit_roots"
		);
		// Its poison ivy and skyris vine climb walls as vanilla's vine does; see WavingWhitelist.followLeaves.
		registerHanging(
				"biomeswevegone:poison_ivy",
				"biomeswevegone:skyris_vine"
		);
		// Its sakura petals, flower patches and clover patches wave without Sway, as vanilla's pink petals do, and so do
		// its jacaranda bushes and hydrangea hedges: see WavingWhitelist. Its leaves come in through #minecraft:leaves. Its leaf piles lie flat and still, as vanilla's
		// leaf litter does, and so do its tiny lily pads and water silk on the water. Its barrel cacti are solid, and its
		// shelf fungi and witch hazel branches stick out of trunks, so they are left alone.
	}

	// ------------------------------------------------------------------
	// Nature's Spirit
	// ------------------------------------------------------------------

	private static void registerNaturesSpirit() {
		registerPlant(
				"natures_spirit:aspen_sapling",
				"natures_spirit:blue_wisteria_sapling",
				"natures_spirit:cedar_sapling",
				"natures_spirit:coconut_sprout",
				"natures_spirit:cypress_sapling",
				"natures_spirit:fir_sapling",
				"natures_spirit:ghaf_sapling",
				"natures_spirit:joshua_sapling",
				"natures_spirit:larch_sapling",
				"natures_spirit:mahogany_sapling",
				"natures_spirit:olive_sapling",
				"natures_spirit:orange_maple_sapling",
				"natures_spirit:palo_verde_sapling",
				"natures_spirit:pink_wisteria_sapling",
				"natures_spirit:purple_wisteria_sapling",
				"natures_spirit:red_maple_sapling",
				"natures_spirit:redwood_sapling",
				"natures_spirit:saxaul_sapling",
				"natures_spirit:sugi_sapling",
				"natures_spirit:white_wisteria_sapling",
				"natures_spirit:willow_sapling",
				"natures_spirit:yellow_maple_sapling"
		);
		// Its flowers, grasses, ferns, succulents, berries, sprouts, shiitake and turnip leaves.
		registerPlant(
				"natures_spirit:anemone",
				"natures_spirit:aureate_succulent",
				"natures_spirit:beach_grass",
				"natures_spirit:black_iris",
				"natures_spirit:blue_iris",
				"natures_spirit:bluebell",
				"natures_spirit:drowsy_succulent",
				"natures_spirit:dwarf_blossoms",
				"natures_spirit:flaxen_fern",
				"natures_spirit:foamy_succulent",
				"natures_spirit:frigid_grass",
				"natures_spirit:green_bearberries",
				"natures_spirit:green_bitter_sprouts",
				"natures_spirit:hibiscus",
				"natures_spirit:imperial_succulent",
				"natures_spirit:lush_fern",
				"natures_spirit:marigold",
				"natures_spirit:melic_grass",
				"natures_spirit:oat_grass",
				"natures_spirit:ornate_succulent",
				"natures_spirit:protea",
				"natures_spirit:purple_bearberries",
				"natures_spirit:purple_bitter_sprouts",
				"natures_spirit:purple_heather",
				"natures_spirit:purple_wildflower",
				"natures_spirit:red_bearberries",
				"natures_spirit:red_bitter_sprouts",
				"natures_spirit:red_heather",
				"natures_spirit:regal_succulent",
				"natures_spirit:ruby_blossoms",
				"natures_spirit:sage_succulent",
				"natures_spirit:scorched_grass",
				"natures_spirit:sedge_grass",
				"natures_spirit:shiitake_mushroom",
				"natures_spirit:tiger_lily",
				"natures_spirit:white_heather",
				"natures_spirit:yellow_wildflower",
				"natures_spirit:desert_turnip_stem"
		);
		// Its tall flowers, grasses, ferns and cattails are two halves of one block, as tall grass is.
		registerPlant(
				"natures_spirit:begonia",
				"natures_spirit:bleeding_heart",
				"natures_spirit:blue_bulbs",
				"natures_spirit:carnation",
				"natures_spirit:cattail",
				"natures_spirit:foxglove",
				"natures_spirit:gardenia",
				"natures_spirit:large_flaxen_fern",
				"natures_spirit:large_lush_fern",
				"natures_spirit:lavender",
				"natures_spirit:silverbush",
				"natures_spirit:snapdragon",
				"natures_spirit:tall_beach_grass",
				"natures_spirit:tall_frigid_grass",
				"natures_spirit:tall_melic_grass",
				"natures_spirit:tall_oat_grass",
				"natures_spirit:tall_scorched_grass",
				"natures_spirit:tall_sedge_grass"
		);
		// Its willow and wisteria vines grow down from the leaves, a block for the tip and another for the rest.
		registerHanging(
				"natures_spirit:willow_vines",
				"natures_spirit:willow_vines_plant",
				"natures_spirit:blue_wisteria_vines",
				"natures_spirit:blue_wisteria_vines_plant",
				"natures_spirit:pink_wisteria_vines",
				"natures_spirit:pink_wisteria_vines_plant",
				"natures_spirit:purple_wisteria_vines",
				"natures_spirit:purple_wisteria_vines_plant",
				"natures_spirit:white_wisteria_vines",
				"natures_spirit:white_wisteria_vines_plant"
		);
		// Its azolla, helvola and lotus flowers wave on the water without Sway: see WavingWhitelist. Its leaves come in
		// through #minecraft:leaves, and its red moss carpet lies still as every carpet does, moving only on a waving leaf
		// (WavingWhitelist.restOnLeaves). Its succulents on walls, polypores and olive branches stick out of what holds
		// them, its coconuts are hard fruit, its lotus stems stand under the water and its alluaudia is a trunk, so they
		// are left alone.
	}

	// ------------------------------------------------------------------
	// Cobblemon
	// ------------------------------------------------------------------

	private static void registerCobblemon() {
		registerPlant(
				"cobblemon:black_apricorn_sapling",
				"cobblemon:blue_apricorn_sapling",
				"cobblemon:green_apricorn_sapling",
				"cobblemon:pink_apricorn_sapling",
				"cobblemon:red_apricorn_sapling",
				"cobblemon:white_apricorn_sapling",
				"cobblemon:yellow_apricorn_sapling",
				"cobblemon:saccharine_sapling"
		);
		// Its mints, galarica nut bush, flowers and crops keep one id as they grow; its medicinal leek grows out of water.
		registerPlant(
				"cobblemon:red_mint",
				"cobblemon:blue_mint",
				"cobblemon:cyan_mint",
				"cobblemon:pink_mint",
				"cobblemon:green_mint",
				"cobblemon:white_mint",
				"cobblemon:galarica_nut_bush",
				"cobblemon:pep_up_flower",
				"cobblemon:medicinal_leek",
				"cobblemon:revival_herb",
				"cobblemon:vivichoke_seeds"
		);
		// Its hearty grains, terrain seeds and tall flowers are two halves of one block, as tall grass is.
		registerPlant(
				"cobblemon:hearty_grains",
				"cobblemon:electric_seed",
				"cobblemon:grassy_seed",
				"cobblemon:misty_seed",
				"cobblemon:psychic_seed",
				"cobblemon:lobaila",
				"cobblemon:lucibell",
				"cobblemon:mistleaf",
				"cobblemon:verdroot",
				"cobblemon:voltaconia"
		);
		// Its wistensu grows down from what it hangs on, a block for the tip and another for the rest, and its big and
		// energy roots hang from the ceiling.
		registerHanging(
				"cobblemon:wistensu",
				"cobblemon:wistensu_vine",
				"cobblemon:big_root",
				"cobblemon:energy_root"
		);
		// Its pauvillea grows any way: up from the ground it sways, down from a ceiling it hangs, and on a wall it stands
		// still.
		registerByFacing(
				"cobblemon:pauvillea"
		);
		// Its pomohana waves without Sway, as vanilla's pink petals do: see WavingWhitelist. Its leaves come in through
		// #minecraft:leaves. Its berry bushes draw their berries with their own renderer, which would not follow a
		// swaying bush; its apricorns stick out of the leaves' sides, its luminous moss lies flat on walls and its mint
		// leaf litter on the ground; so they are left alone.
	}

	// ------------------------------------------------------------------
	// Extra vanilla blocks added in newer versions
	// ------------------------------------------------------------------

	private static void registerExtraVanilla() {
		registerPlant(
				"minecraft:red_shrub",
				"minecraft:poplar_sapling"
		);
		// Plants of newer versions that a backport mod adds to an older one under vanilla's own ids (VanillaBackport):
		// Sway only knows the plants of the version it is built for. Found by id like any other, so no mod is named, and
		// left alone where Sway has them already.
		registerPlantIfNew(
				"minecraft:bush",
				"minecraft:firefly_bush",
				"minecraft:short_dry_grass",
				"minecraft:tall_dry_grass",
				"minecraft:closed_eyeblossom",
				"minecraft:open_eyeblossom",
				"minecraft:cactus_flower",
				"minecraft:pale_oak_sapling"
		);

		registerHanging(
				"minecraft:pale_hanging_moss",
				"minecraft:hanging_roots"
		);
	}

	// ------------------------------------------------------------------
	// Snow! Real Magic
	// ------------------------------------------------------------------

	/**
	 * Snow! Real Magic lets snow settle on plants: the plant's block becomes its snow layer block, which keeps the
	 * plant inside its block entity and draws it through the plant's own model, at the same position, before the snow.
	 * Sway pushes a position only when the block there has a pipeline, so the snow block gets one -- to be found and
	 * pushed, not to be bent. The plant drawn inside it is still wrapped by Sway, which bends it by its own pipeline
	 * from the push at that position; the snow is drawn with vanilla's model, which Sway leaves alone. A pipeline
	 * with a deformation would bend the snow too, and the plant twice.
	 * <p>
	 * Up to 10.x (1.20.1) one block holds plants, snowrealmagic:snow; from 12.x (1.21.1) the others below do too, a
	 * tall plant's two halves each in its own.
	 */
	private static void registerSnowRealMagic() {
		for (String id : new String[] {
				"snowrealmagic:snow",
				"snowrealmagic:snow_extra_collision",
				"snowrealmagic:snowy_plant",
				"snowrealmagic:snowy_double_plant_lower",
				"snowrealmagic:snowy_double_plant_upper"}) {
			lookup(id).ifPresent(block -> {
				SwayAPI.setBlockPipeline(block, List.of(
						BuiltinBehaviors.ENTITY_COLLISION_KEY,
						BuiltinBehaviors.PROXIMITY_FORCE_KEY,
						BuiltinBehaviors.multiplierKey(1.0F)
				));
				snowRealMagicRegistered = true;
			});
		}
	}

	// ------------------------------------------------------------------
	// Registration helpers. All lookups are optional.
	// ------------------------------------------------------------------

	private static void registerPlant(String... ids) {
		for (String id : ids) {
			lookup(id).ifPresent(block -> SwayAPI.register(block, 1.0F));
		}
	}

	private static void registerStackable(String... ids) {
		for (String id : ids) {
			lookup(id).ifPresent(block -> {
				SugarCaneMultiblockBehavior.addBlock(block);
				SwayAPI.setBlockPipeline(block, List.of(
						BuiltinBehaviors.ENTITY_COLLISION_KEY,
						BuiltinBehaviors.PROXIMITY_FORCE_KEY,
						BuiltinBehaviors.SUGAR_CANE_MULTIBLOCK_KEY,
						BuiltinBehaviors.SUGAR_CANE_DEFORMATION_KEY,
						BuiltinBehaviors.multiplierKey(1.0F)
				));
			});
		}
	}

	/** A plant that grows any way, told apart by its facing; see FacingPlants. */
	private static void registerByFacing(String... ids) {
		for (String id : ids) {
			lookup(id).ifPresent(FacingPlants::register);
		}
	}

	/** As registerPlant, for a block Sway may know already on this version, which is then left as Sway has it. */
	private static void registerPlantIfNew(String... ids) {
		for (String id : ids) {
			lookup(id).filter(block -> !SwayAPI.isInteractive(block)).ifPresent(block -> SwayAPI.register(block, 1.0F));
		}
	}

	private static void registerHanging(String... ids) {
		for (String id : ids) {
			lookup(id).ifPresent(block -> {
				HangingVineMultiblockBehavior.addBlock(block);
				SwayAPI.setBlockPipeline(block, List.of(
						BuiltinBehaviors.ENTITY_COLLISION_KEY,
						BuiltinBehaviors.PROXIMITY_FORCE_KEY,
						BuiltinBehaviors.HANGING_VINE_MULTIBLOCK_KEY,
						BuiltinBehaviors.HANGING_VINE_DEFORMATION_KEY,
						BuiltinBehaviors.VINE_CLIMB_TENSION_KEY,
						BuiltinBehaviors.multiplierKey(1.0F)
				));
			});
		}
	}

	private static Optional<Block> lookup(String id) {
		try {
			/*? >= 1.21.11 {*/
			Identifier /*?} else {*/
					/*ResourceLocation *//*?} */ identifier = /*? >= 1.21.11 {*/ Identifier /*?} else {*/ /*ResourceLocation *//*?} */
					./*? >1.20.1 {*/parse/*?} else { */ /*tryParse*//*?} */(id);
			Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(identifier)
					.filter(b -> b != Blocks.AIR);
			if (block.isPresent()) {
				found++;
				REGISTERED.add(block.get());
			} else {
				missing++;
				ModTemplate.LOGGER.debug("Foliage compat: {} not present, skipping", id);
			}
			return block;
		} catch (Exception e) {
			missing++;
			return Optional.empty();
		}
	}
}
