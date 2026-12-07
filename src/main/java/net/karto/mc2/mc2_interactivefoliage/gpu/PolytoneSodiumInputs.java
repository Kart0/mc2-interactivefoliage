package net.karto.mc2.mc2_interactivefoliage.gpu;

//? >=1.21.11 && <26.3 {
/*import net.karto.mc2.mc2_interactivefoliage.ModTemplate;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.util.Map;

/^*
 * What a resource pack hands Sodium's chunk shaders through Polytone, handed to the renderer's copy of them too.
 * <p>
 * A pack's shader modifiers (assets/sodium/polytone/shader_modifiers/blocks/block_layer_opaque.json) are uniform blocks
 * of values Polytone works out every frame -- the pack's options, the rain, the wetness -- and Polytone binds them to a
 * render pipeline by the name of its shaders. The copy is compiled under names of its own, so it went without them, and a
 * pack's shaders read zeros in their place: Vanilla Custom Shading drew the foliage near black. So the copy's names are
 * led to the same list as Sodium's, in Polytone's own map, checked every frame the copy is drawn, as a reload builds the
 * map again.
 * <p>
 * Polytone is not compiled against: its manager is read by name. Where it is missing or written otherwise, nothing is
 * shared.
 ^/
final class PolytoneSodiumInputs {

	/^* Sodium's chunk shaders, as a pack's shader modifiers name them. ^/
	private static final Identifier SODIUM = Identifier.fromNamespaceAndPath("sodium", "blocks/block_layer_opaque");

	private static Map<Identifier, Object> byShader;
	private static boolean failed;

	private PolytoneSodiumInputs() {
	}

	/^* Leads each of these shader names to whatever Polytone binds to Sodium's chunk shaders. ^/
	static void shareWith(Identifier... ours) {
		if (failed) {
			return;
		}
		if (byShader == null) {
			if (!ModTemplate.xplat().isModLoaded("polytone")) {
				failed = true;
				return;
			}
			try {
				Object manager = Class.forName("net.mehvahdjukaar.polytone.Polytone", false,
						PolytoneSodiumInputs.class.getClassLoader()).getField("SHADER_UNIFORMS").get(null);
				Field field = manager.getClass().getDeclaredField("byShader");
				field.setAccessible(true);
				@SuppressWarnings("unchecked")
				Map<Identifier, Object> map = (Map<Identifier, Object>) field.get(manager);
				byShader = map;
			} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
				// A Polytone without shader modifiers, or with them kept otherwise.
				failed = true;
				return;
			}
		}
		Object sodium = byShader.get(SODIUM);
		for (Identifier id : ours) {
			if (sodium == null) {
				byShader.remove(id);
			} else if (byShader.get(id) != sodium) {
				byShader.put(id, sodium);
			}
		}
	}
}
*///?}
