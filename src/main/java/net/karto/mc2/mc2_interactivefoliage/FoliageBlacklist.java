package net.karto.mc2.mc2_interactivefoliage;

import com.google.gson.annotations.SerializedName;
import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageSplit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

//? >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The player's own blacklist: blocks, block tags or single block states, each with what it takes away from them -- the
 * interaction, the animation (the calm sway and the weather's wind), or both.
 * <p>
 * Nothing is taken out of Sway: a block the player keeps from being pushed is skipped where Sway works out the pushes
 * ({@code SwayEngineMixin}), so it applies at once and alike on the GPU and in the chunk mesh. A block that loses its
 * animation keeps its pushes and stands still otherwise; one of the waving whitelist, which nothing pushes, is then left
 * to the chunk mesh as if it were not on it.
 * <p>
 * Read on the meshing threads: the rules are rebuilt whole and swapped in at once.
 */
public final class FoliageBlacklist {

	/** Taken away from a block: nothing pushes it. */
	private static final int NO_PUSH = 1;
	/** Taken away from a block: it neither sways in calm weather nor moves in the weather's wind. */
	private static final int NO_WAVE = 2;

	/** What a line of the blacklist takes away, as its button cycles through them. */
	public enum Mode {
		@SerializedName("no_interaction") NO_INTERACTION("no_interaction", NO_PUSH),
		@SerializedName("no_animation") NO_ANIMATION("no_animation", NO_WAVE),
		@SerializedName("disabled") DISABLED("disabled", NO_PUSH | NO_WAVE);

		private final String name;
		private final int flags;

		Mode(String name, int flags) {
			this.name = name;
			this.flags = flags;
		}

		public String translationKey() {
			return "config.mc2_interactivefoliage.blacklist.mode." + name;
		}
	}

	/** A line of the blacklist as saved: what the player wrote, and what it takes away. */
	public static final class Entry {
		public String block;
		public Mode mode;

		public Entry(String block, Mode mode) {
			this.block = block;
			this.mode = mode;
		}
	}

	/** What the text of a line names, as the screen shows it: nothing yet, something this game has, or not. */
	public enum Check {
		EMPTY, KNOWN, UNKNOWN
	}

	/** A line read: the block or tag it names, the states it is narrowed to, and what it takes away. */
	private record Rule(Block block, TagKey<Block> tag, Map<Property<?>, Comparable<?>> states, int flags) {

		boolean matches(BlockState state) {
			for (Map.Entry<Property<?>, Comparable<?>> wanted : states.entrySet()) {
				if (!state.hasProperty(wanted.getKey()) || !state.getValue(wanted.getKey()).equals(wanted.getValue())) {
					return false;
				}
			}
			return true;
		}
	}

	private record Rules(Map<Block, List<Rule>> byBlock, List<Rule> tags) {

		static final Rules NONE = new Rules(Map.of(), List.of());

		boolean isEmpty() {
			return byBlock.isEmpty() && tags.isEmpty();
		}

		int flagsOf(BlockState state) {
			int flags = 0;
			List<Rule> rules = byBlock.get(state.getBlock());
			if (rules != null) {
				for (Rule rule : rules) {
					if (rule.matches(state)) {
						flags |= rule.flags;
					}
				}
			}
			// A tag is asked at the time: the world's tags only arrive with it, and change with its data packs.
			for (Rule rule : tags) {
				if (state.is(rule.tag)) {
					flags |= rule.flags;
				}
			}
			return flags;
		}
	}

	private static volatile Rules rules = Rules.NONE;

	private FoliageBlacklist() {
	}

	/**
	 * Reads the saved lines: once the blocks are registered, and again whenever the player changes them. Returns which
	 * block states that changed anything for.
	 */
	public static Predicate<BlockState> reload() {
		Rules before = rules;
		Rules after = compile(FoliageSettings.blacklist());
		rules = after;
		return state -> before.flagsOf(state) != after.flagsOf(state);
	}

	/** Whether nothing pushes this block. */
	public static boolean unpushed(BlockState state) {
		Rules current = rules;
		return !current.isEmpty() && (current.flagsOf(state) & NO_PUSH) != 0;
	}

	/** Whether this block stands still but for pushes: no calm sway and no weather wind. */
	public static boolean still(BlockState state) {
		Rules current = rules;
		return !current.isEmpty() && (current.flagsOf(state) & NO_WAVE) != 0;
	}

	/**
	 * Whether the GPU renderer leaves this block to the chunk mesh: disabled, or a block of the waving whitelist that no
	 * longer waves, which nothing pushes either.
	 */
	public static boolean leftToChunkMesh(BlockState state) {
		Rules current = rules;
		if (current.isEmpty()) {
			return false;
		}
		int flags = current.flagsOf(state);
		return flags == (NO_PUSH | NO_WAVE) || (flags & NO_WAVE) != 0 && !GpuFoliageSplit.bends(state.getBlock());
	}

	/** What a line's text names: a block, a block with some of its states, or a tag, as {@code #namespace:path}. */
	public static Check check(String text) {
		String trimmed = text.trim();
		if (trimmed.isEmpty()) {
			return Check.EMPTY;
		}
		return parse(trimmed, 0) != null ? Check.KNOWN : Check.UNKNOWN;
	}

	private static Rules compile(List<Entry> entries) {
		Map<Block, List<Rule>> byBlock = new IdentityHashMap<>();
		List<Rule> tags = new ArrayList<>();
		for (Entry entry : entries) {
			if (entry.block == null || entry.mode == null) {
				continue;
			}
			Rule rule = parse(entry.block.trim(), entry.mode.flags);
			if (rule == null) {
				continue;
			}
			if (rule.tag != null) {
				tags.add(rule);
			} else {
				byBlock.computeIfAbsent(rule.block, block -> new ArrayList<>()).add(rule);
			}
		}
		return byBlock.isEmpty() && tags.isEmpty() ? Rules.NONE : new Rules(byBlock, List.copyOf(tags));
	}

	/** Reads one line, or null if it names nothing this game has. */
	private static Rule parse(String text, int flags) {
		if (text.startsWith("#")) {
			//? >=1.21.11 {
			Identifier id = Identifier.tryParse(text.substring(1));
			//?} else {
			/*ResourceLocation id = ResourceLocation.tryParse(text.substring(1));
			*///?}
			if (id == null) {
				return null;
			}
			TagKey<Block> tag = TagKey.create(Registries.BLOCK, id);
			// Out of a world the tags are not there to be asked: what is written is taken as it is.
			if (Minecraft.getInstance().level != null && !BuiltInRegistries.BLOCK.getTagOrEmpty(tag).iterator().hasNext()) {
				return null;
			}
			return new Rule(null, tag, Map.of(), flags);
		}
		int open = text.indexOf('[');
		String name = open < 0 ? text : text.substring(0, open);
		//? >=1.21.11 {
		Identifier id = Identifier.tryParse(name);
		//?} else {
		/*ResourceLocation id = ResourceLocation.tryParse(name);
		*///?}
		Block block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
		if (block == null) {
			return null;
		}
		Map<Property<?>, Comparable<?>> states = new IdentityHashMap<>();
		if (open >= 0) {
			if (!text.endsWith("]")) {
				return null;
			}
			String inside = text.substring(open + 1, text.length() - 1).trim();
			if (!inside.isEmpty()) {
				for (String pair : inside.split(",")) {
					int equals = pair.indexOf('=');
					if (equals < 0) {
						return null;
					}
					Property<?> property = block.getStateDefinition().getProperty(pair.substring(0, equals).trim());
					if (property == null) {
						return null;
					}
					Comparable<?> value = property.getValue(pair.substring(equals + 1).trim()).orElse(null);
					if (value == null) {
						return null;
					}
					states.put(property, value);
				}
			}
		}
		return new Rule(block, null, states, flags);
	}
}
