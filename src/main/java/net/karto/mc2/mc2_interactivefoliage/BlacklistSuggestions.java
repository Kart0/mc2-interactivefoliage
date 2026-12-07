package net.karto.mc2.mc2_interactivefoliage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

//? >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the blacklist screen offers while a line is typed, as the chat offers a command's arguments: block ids, block tags
 * after a {@code #}, and inside {@code [...]} the block's properties and then their values.
 */
final class BlacklistSuggestions {

	/** One suggestion: the whole line it leaves, and the part of it the list shows. */
	record Suggestion(String line, String label) {
	}

	/** Enough to choose from; the rest come as more is typed. */
	private static final int MAX = 100;

	private List<String> blockIds;
	private List<String> tagIds;

	/** The suggestions for a line as typed so far, best first: none for a blank line. */
	List<Suggestion> forLine(String text) {
		List<Suggestion> found = new ArrayList<>();
		if (text.isBlank()) {
			return found;
		}
		int open = text.indexOf('[');
		if (text.startsWith("#")) {
			for (String tag : matching(tagIds(), text.substring(1))) {
				found.add(new Suggestion("#" + tag, "#" + tag));
			}
		} else if (open >= 0) {
			states(text, open, found);
		} else {
			for (String id : matching(blockIds(), text)) {
				found.add(new Suggestion(id, id));
			}
			// A block written whole with states of its own can be narrowed to some of them.
			Block block = block(text);
			if (block != null && !block.getStateDefinition().getProperties().isEmpty()) {
				found.add(0, new Suggestion(text + "[", "["));
			}
		}
		return found;
	}

	/** Inside the brackets: the properties not named yet, a property's values after its {@code =}, then how to go on. */
	private void states(String text, int open, List<Suggestion> found) {
		if (text.indexOf(']') >= 0) {
			return;
		}
		Block block = block(text.substring(0, open));
		if (block == null) {
			return;
		}
		int start = Math.max(text.lastIndexOf(','), open) + 1;
		String prefix = text.substring(0, start);
		String part = text.substring(start);
		Set<String> named = new TreeSet<>();
		for (String pair : text.substring(open + 1, start).split(",")) {
			int equals = pair.indexOf('=');
			if (equals > 0) {
				named.add(pair.substring(0, equals).trim());
			}
		}
		int equals = part.indexOf('=');
		if (equals < 0) {
			for (Property<?> property : block.getStateDefinition().getProperties()) {
				if (!named.contains(property.getName()) && property.getName().startsWith(part.trim())) {
					found.add(new Suggestion(prefix + property.getName() + "=", property.getName() + "="));
				}
			}
			return;
		}
		Property<?> property = block.getStateDefinition().getProperty(part.substring(0, equals).trim());
		if (property == null) {
			return;
		}
		String typed = part.substring(equals + 1).trim();
		String head = prefix + part.substring(0, equals + 1);
		for (String value : valueNames(property)) {
			if (value.equals(typed)) {
				// A value written whole: close the brackets, or name another property.
				found.add(new Suggestion(head + value + "]", "]"));
				if (named.size() + 1 < block.getStateDefinition().getProperties().size()) {
					found.add(new Suggestion(head + value + ",", ","));
				}
			} else if (value.startsWith(typed)) {
				found.add(new Suggestion(head + value, value));
			}
		}
	}

	private static <T extends Comparable<T>> List<String> valueNames(Property<T> property) {
		List<String> names = new ArrayList<>();
		for (T value : property.getPossibleValues()) {
			names.add(property.getName(value));
		}
		return names;
	}

	/**
	 * The ids that hold what was typed, those starting with it first -- whole, or after the namespace, so {@code fern}
	 * finds {@code minecraft:fern} -- then those holding it anywhere.
	 */
	private static List<String> matching(List<String> ids, String typed) {
		String wanted = typed.trim();
		List<String> starting = new ArrayList<>();
		List<String> holding = new ArrayList<>();
		for (String id : ids) {
			if (id.startsWith(wanted) || id.substring(id.indexOf(':') + 1).startsWith(wanted)) {
				starting.add(id);
			} else if (id.contains(wanted)) {
				holding.add(id);
			}
		}
		starting.addAll(holding);
		return starting.size() > MAX ? starting.subList(0, MAX) : starting;
	}

	private List<String> blockIds() {
		if (blockIds == null) {
			blockIds = new ArrayList<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				blockIds.add(BuiltInRegistries.BLOCK.getKey(block).toString());
			}
			blockIds.sort(Comparator.naturalOrder());
		}
		return blockIds;
	}

	/** The block tags the world has; none out of a world, where the tags are not there yet. */
	private List<String> tagIds() {
		if (tagIds == null) {
			Set<String> tags = new TreeSet<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				block.builtInRegistryHolder().tags().forEach(tag -> tags.add(tag.location().toString()));
			}
			tagIds = new ArrayList<>(tags);
		}
		return tagIds;
	}

	private static Block block(String id) {
		//? >=1.21.11 {
		Identifier key = Identifier.tryParse(id.trim());
		//?} else {
		/*ResourceLocation key = ResourceLocation.tryParse(id.trim());
		*///?}
		return key == null ? null : BuiltInRegistries.BLOCK.getOptional(key).orElse(null);
	}
}
