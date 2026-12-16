package net.karto.mc2.mc2_interactivefoliage.gpu;

import net.karto.mc2.mc2_interactivefoliage.ModTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
//? neoforge && >=26.1.2 {
/*import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
*///?}

/**
 * Terrain Slabs lets plants grow on bottom slabs, and lowers them half a block onto the slab where their model is asked
 * for its geometry through the rendering API. The renderer meshes from the plain model underneath, so it never sees that
 * and the plant floats; it lowers the plant the same way instead, by the same rule.
 */
final class TerrainSlabsCompat {

	private static final String MOD_ID = "terrain_slabs";
	private static final String HELPER = "net.countered.terrainslabs.util.OnTopHelper";
	private static final String VALID_ON_TOP = "terrain_slabs$isStateValidOnTop";
	/** How far Terrain Slabs lowers a plant standing on a bottom slab. */
	private static final float SLAB_DROP = -0.5F;

	/** Which plants Terrain Slabs lowers onto a slab, or null while it is not installed. */
	private static final MethodHandle LOWERS = findRule();

	private TerrainSlabsCompat() {
	}

	private static MethodHandle findRule() {
		if (!ModTemplate.xplat().isModLoaded(MOD_ID)) {
			return null;
		}
		try {
			Class<?> helper = Class.forName(HELPER, false, TerrainSlabsCompat.class.getClassLoader());
			return MethodHandles.publicLookup().findStatic(helper, VALID_ON_TOP,
					MethodType.methodType(boolean.class, BlockState.class));
		} catch (ReflectiveOperationException | LinkageError e) {
			ModTemplate.LOGGER.warn("Terrain Slabs is installed, but not a version the GPU renderer knows: plants on its "
					+ "slabs may float while the renderer draws them", e);
			return null;
		}
	}

	/**
	 * How far to move this plant up or down from its block: half a block down onto the bottom slab it stands on, as
	 * Terrain Slabs draws it, or not at all. The upper half of a tall plant follows the slab under its lower half.
	 */
	static float offsetY(BlockGetter level, BlockPos pos, BlockState state) {
		if (LOWERS == null) {
			return 0.0F;
		}
		boolean upperHalf = state.getBlock() instanceof DoublePlantBlock
				&& state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
		BlockState ground = level.getBlockState(pos.below(upperHalf ? 2 : 1));
		if (!(ground.getBlock() instanceof SlabBlock) || ground.getValue(SlabBlock.TYPE) != SlabType.BOTTOM) {
			return 0.0F;
		}
		try {
			return (boolean) LOWERS.invokeExact(state) ? SLAB_DROP : 0.0F;
		} catch (Throwable e) {
			return 0.0F;
		}
	}
	//? neoforge && >=26.1.2 {
	/*private static final String NEOFORGE_MODEL = "net.countered.terrainslabs.neoforge.model.SlabOffsetModel";
	/^* Per model the renderer meshes from: whether Terrain Slabs' own wrapper is somewhere inside it. ^/
	private static final Map<BlockStateModel, Boolean> LOWERS_ITSELF = new ConcurrentHashMap<>();

	/^*
	 * How far to move this plant's mesh up or down from its block. On NeoForge, Terrain Slabs wraps the plant's model
	 * in one of its own that lowers the parts as soon as the block's position comes with the call, as it does when the
	 * renderer meshes through the game's block renderer. Where that wrapper sits inside the model the renderer meshes
	 * from (Sway's and Terrain Slabs' bake handlers run in no set order), the parts come out lowered already and are
	 * not moved again.
	 ^/
	static float meshOffsetY(BlockGetter level, BlockPos pos, BlockState state, BlockStateModel model) {
		if (LOWERS == null || LOWERS_ITSELF.computeIfAbsent(model, TerrainSlabsCompat::holdsSlabModel)) {
			return 0.0F;
		}
		return offsetY(level, pos, state);
	}

	/^* Walks the models wrapped one inside another, a few deep, looking for Terrain Slabs' wrapper. ^/
	private static boolean holdsSlabModel(BlockStateModel model) {
		Object current = model;
		try {
			for (int depth = 0; current != null && depth < 8; depth++) {
				if (current.getClass().getName().equals(NEOFORGE_MODEL)) {
					return true;
				}
				Object next = null;
				for (Class<?> type = current.getClass(); type != null && type != Object.class && next == null;
						type = type.getSuperclass()) {
					for (Field field : type.getDeclaredFields()) {
						if (Modifier.isStatic(field.getModifiers())
								|| !BlockStateModel.class.isAssignableFrom(field.getType())) {
							continue;
						}
						field.setAccessible(true);
						Object value = field.get(current);
						if (value != null && value != current) {
							next = value;
							break;
						}
					}
				}
				current = next;
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			ModTemplate.LOGGER.debug("Could not look inside a plant's model for Terrain Slabs' wrapper", e);
		}
		return false;
	}
	*///?}
}
