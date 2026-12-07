package net.karto.mc2.mc2_interactivefoliage;

import com.github.razorplay01.sway.api.SwayAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

//? >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

import java.util.ArrayList;
import java.util.List;

/**
 * Blocks Sway registers that it should not, taken back out of its registry: they stay plain vanilla blocks, with no
 * interaction in either renderer, and the GPU renderer, which only draws what Sway bends, leaves them to the chunk.
 * <p>
 * Provisional: Sway's author has been asked to drop these himself, and this list goes once a Sway release does. Uses
 * Sway's own public API, never a patch of its code. Runs right after ModCompatRegistry, before any model is baked.
 */
public final class SwayRemovals {

	private static boolean initialized;
	private static int removed;

	private SwayRemovals() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		vanilla();
		ModTemplate.LOGGER.info("Sway removals: {} blocks taken out of Sway", removed);
	}

	// ------------------------------------------------------------------
	// Vanilla
	// ------------------------------------------------------------------

	/** Flat on the ground, or clinging to walls and ceilings. */
	private static final List<String> FLAT = List.of(
			"minecraft:moss_carpet",
			"minecraft:glow_lichen",
			"minecraft:spore_blossom"
	);
	/**
	 * Solid enough to be stood on, or built from blocks that are: big dripleaf is a platform the player stands on, which
	 * the game tilts itself, and its collision box would stay where a sway left it.
	 */
	private static final List<String> SOLID = List.of(
			"minecraft:chorus_flower",
			"minecraft:chorus_plant",
			"minecraft:big_dripleaf",
			"minecraft:big_dripleaf_stem"
	);

	private static void vanilla() {
		remove(FLAT);
		remove(SOLID);
	}

	/** The blocks taken out, by id, as the blacklist screen shows them: fixed, and only those this game has. */
	public static List<String> ids() {
		List<String> ids = new ArrayList<>();
		for (List<String> group : List.of(FLAT, SOLID)) {
			for (String id : group) {
				if (block(id) != null) {
					ids.add(id);
				}
			}
		}
		return ids;
	}

	// ------------------------------------------------------------------
	// Helper. Every lookup is optional.
	// ------------------------------------------------------------------

	private static void remove(List<String> ids) {
		for (String id : ids) {
			Block block = block(id);
			if (block != null && SwayAPI.isInteractive(block)) {
				SwayAPI.getRegistry().remove(block);
				SwayAPI.setBlockPipeline(block, List.of());
				removed++;
			}
		}
	}

	private static Block block(String id) {
		//? >=1.21.11 {
		Identifier key = Identifier.tryParse(id);
		//?} else {
		/*ResourceLocation key = ResourceLocation.tryParse(id);
		*///?}
		return key == null ? null : BuiltInRegistries.BLOCK.getOptional(key).orElse(null);
	}
}
