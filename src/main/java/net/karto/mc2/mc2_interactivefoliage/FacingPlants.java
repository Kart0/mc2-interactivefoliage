package net.karto.mc2.mc2_interactivefoliage;

import com.github.razorplay01.sway.api.SwayAPI;
import com.github.razorplay01.sway.api.behavior.BehaviorKey;
import com.github.razorplay01.sway.api.behavior.SwayBehavior;
import com.github.razorplay01.sway.api.behavior.context.ForceAccumulator;
import com.github.razorplay01.sway.api.behavior.context.SwayBehaviorContext;
import com.github.razorplay01.sway.api.behavior.contributors.DeformationContributor;
import com.github.razorplay01.sway.api.behavior.contributors.ForceContributor;
import com.github.razorplay01.sway.api.behavior.contributors.MultiBlockContributor;
import com.github.razorplay01.sway.client.SwayData;
import com.github.razorplay01.sway.client.behavior.BuiltinBehaviors;
import com.github.razorplay01.sway.client.behavior.deformation.HangingVineDeformation;
import com.github.razorplay01.sway.client.behavior.deformation.SugarCaneDeformation;
import com.github.razorplay01.sway.client.behavior.force.VineClimbTensionBehavior;
import com.github.razorplay01.sway.client.behavior.multiblock.HangingVineMultiblockBehavior;
import com.github.razorplay01.sway.client.behavior.multiblock.SugarCaneMultiblockBehavior;
import com.github.razorplay01.sway.client.render.VertexMutator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Plants of one block that grow in any direction, told apart by their facing: up from the ground they bend as a stalk,
 * as sugar cane does; down from a ceiling they hang, as weeping vines do; out of a wall they stand still. Sway gives a
 * block one behaviour whatever its state, so the block is handed both, each wrapped to apply only to its own facing.
 */
public final class FacingPlants {
	/** Every block registered here, with its facing property. */
	private static final Map<Block, Property<?>> FACING = new IdentityHashMap<>();

	private static BehaviorKey stackKey;
	private static BehaviorKey stackDeformationKey;
	private static BehaviorKey hangKey;
	private static BehaviorKey hangDeformationKey;
	private static BehaviorKey hangTensionKey;

	private FacingPlants() {
	}

	/** Hands this block to Sway as a stalk where it faces up and a hanging vine where it faces down. */
	static void register(Block block) {
		Property<?> facing = block.getStateDefinition().getProperty("facing");
		if (facing == null || !Direction.class.equals(facing.getValueClass())) {
			ModTemplate.LOGGER.warn("Foliage compat: {} has no facing to tell how it grows, skipping", block);
			return;
		}
		registerBehaviors();
		FACING.put(block, facing);
		SugarCaneMultiblockBehavior.addBlock(block);
		HangingVineMultiblockBehavior.addBlock(block);
		SwayAPI.setBlockPipeline(block, List.of(
				BuiltinBehaviors.ENTITY_COLLISION_KEY,
				BuiltinBehaviors.PROXIMITY_FORCE_KEY,
				stackKey,
				stackDeformationKey,
				hangKey,
				hangDeformationKey,
				hangTensionKey,
				BuiltinBehaviors.multiplierKey(1.0F)
		));
	}

	/** Whether this block hangs: a hanging vine, or a block registered here that faces down. */
	public static boolean isHanging(BlockState state) {
		Property<?> facing = FACING.get(state.getBlock());
		return facing == null ? HangingVineMultiblockBehavior.isHangingVine(state)
				: state.getValue(facing) == Direction.DOWN;
	}

	/** Whether this is a block registered here growing out of a wall, which stands still. */
	public static boolean leftStill(BlockState state) {
		Property<?> facing = FACING.get(state.getBlock());
		return facing != null && state.getValue(facing) instanceof Direction direction
				&& direction.getAxis().isHorizontal();
	}

	private static boolean faces(BlockState state, Direction direction) {
		Property<?> facing = FACING.get(state.getBlock());
		return facing != null && state.getValue(facing) == direction;
	}

	private static void registerBehaviors() {
		if (stackKey != null) {
			return;
		}
		Predicate<BlockState> up = state -> faces(state, Direction.UP);
		Predicate<BlockState> down = state -> faces(state, Direction.DOWN);
		stackKey = register("facing_up_stack", new MultiBlock(SugarCaneMultiblockBehavior.INSTANCE, up));
		stackDeformationKey = register("facing_up_stack_deformation", new Deformation(SugarCaneDeformation.INSTANCE, up));
		hangKey = register("facing_down_hang", new MultiBlock(HangingVineMultiblockBehavior.INSTANCE, down));
		hangDeformationKey = register("facing_down_hang_deformation", new Deformation(HangingVineDeformation.INSTANCE, down));
		hangTensionKey = register("facing_down_hang_tension", new Force(VineClimbTensionBehavior.INSTANCE, down));
	}

	private static BehaviorKey register(String path, SwayBehavior behavior) {
		BehaviorKey key = BehaviorKey.create(ModTemplate.MOD_ID, path);
		SwayAPI.registerBehavior(key, behavior);
		return key;
	}

	/** One of Sway's multiblock behaviours, for the states of one facing only. */
	private record MultiBlock(MultiBlockContributor delegate, Predicate<BlockState> facing) implements MultiBlockContributor {
		@Override
		public boolean appliesTo(BlockState state) {
			return facing.test(state) && delegate.appliesTo(state);
		}

		@Override
		public Float getDecayRateOverride() {
			return delegate.getDecayRateOverride();
		}

		@Override
		public Float getSmoothnessOverride() {
			return delegate.getSmoothnessOverride();
		}

		@Override
		public BlockPos getAnchorPosition(BlockPos pos, BlockState state) {
			return delegate.getAnchorPosition(pos, state);
		}

		@Override
		public Collection<BlockPos> getLinkedBlocks(BlockPos pos, BlockState state, ClientLevel level) {
			return delegate.getLinkedBlocks(pos, state, level);
		}

		@Override
		public boolean shouldPropagateForceToLinked() {
			return delegate.shouldPropagateForceToLinked();
		}
	}

	/** One of Sway's deformations, for the states of one facing only. */
	private record Deformation(DeformationContributor delegate, Predicate<BlockState> facing)
			implements DeformationContributor {
		@Override
		public boolean appliesTo(BlockState state) {
			return facing.test(state) && delegate.appliesTo(state);
		}

		@Override
		public Float getDecayRateOverride() {
			return delegate.getDecayRateOverride();
		}

		@Override
		public Float getSmoothnessOverride() {
			return delegate.getSmoothnessOverride();
		}

		@Override
		public float getVertexWeight(float localY, BlockState state, BlockPos pos) {
			return delegate.getVertexWeight(localY, state, pos);
		}

		@Override
		public float getDeformationScale(BlockState state, BlockPos pos) {
			return delegate.getDeformationScale(state, pos);
		}

		@Override
		public void transformQuad(VertexMutator mutator, SwayData data, BlockState state, BlockPos pos) {
			delegate.transformQuad(mutator, data, state, pos);
		}
	}

	/** One of Sway's forces, for the states of one facing only. */
	private record Force(ForceContributor delegate, Predicate<BlockState> facing) implements ForceContributor {
		@Override
		public boolean appliesTo(BlockState state) {
			return facing.test(state) && delegate.appliesTo(state);
		}

		@Override
		public Float getDecayRateOverride() {
			return delegate.getDecayRateOverride();
		}

		@Override
		public Float getSmoothnessOverride() {
			return delegate.getSmoothnessOverride();
		}

		@Override
		public void contributeForce(BlockPos pos, BlockState state, Entity entity, SwayBehaviorContext context,
				ForceAccumulator accumulator) {
			delegate.contributeForce(pos, state, entity, context, accumulator);
		}

		@Override
		public float clampMaxIntensity(float intensity, SwayBehaviorContext context) {
			return delegate.clampMaxIntensity(intensity, context);
		}
	}
}
