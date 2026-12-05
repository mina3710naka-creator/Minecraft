package com.songmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 休符。いま鳴っている場所(信号の先頭のリピーター)の前と後ろのリピーターを壊し、{@link #REST_TICKS} tick(1 秒)後に元へ戻す。
 *
 * <p>信号が途切れるので、曲はそこで止まる。戻したあとも続きは流れない(もう一度ボタンを押すと最初から)。
 */
public final class SongRest {

	/** 休む長さ(tick)。20 = 1 秒 */
	public static final int REST_TICKS = 20;

	private static final class Task {
		final ServerLevel level;
		final SongRegistry.Entry entry;
		final long due;
		final BlockPos before;
		final BlockState beforeState;
		final BlockPos after;
		final BlockState afterState;
		/** 戻したあとに、この番号の幹のリピーターへ信号を入れる(途中から再生する)。-1 なら入れない */
		final int injectIdx;

		Task(ServerLevel level, SongRegistry.Entry entry, long due, BlockPos before, BlockState beforeState,
				BlockPos after, BlockState afterState, int injectIdx) {
			this.injectIdx = injectIdx;
			this.level = level;
			this.entry = entry;
			this.due = due;
			this.before = before;
			this.beforeState = beforeState;
			this.after = after;
			this.afterState = afterState;
		}
	}

	private static final List<Task> TASKS = new ArrayList<>();

	private SongRest() {
	}

	/** その曲が休符のあいだか(復元されるまで) */
	public static synchronized boolean resting(SongRegistry.Entry entry) {
		for (Task t : TASKS) {
			if (t.entry == entry) {
				return true;
			}
		}
		return false;
	}

	/** @return プレイヤーに見せるメッセージ */
	public static synchronized String use(ServerPlayer p) {
		ServerLevel level = (ServerLevel) p.level();
		SongRegistry.Playing playing = SongRegistry.playing(level, p.position());
		if (playing == null) {
			return "いま鳴っている曲がありません(休符は、曲が流れているときに使います)";
		}
		SongRegistry.Entry e = playing.entry();
		if (resting(e)) {
			return "いま休符の最中です";
		}
		if (!breakAround(level, e, playing.index(), -1)) {
			return "前後にリピーターがありません";
		}
		teleportToStart(p, level, e);
		return "休符: 前後のリピーターを壊して曲を止め、最初の場所へ戻りました(" + REST_TICKS / 20.0 + " 秒後に回路が元へ戻ります)";
	}

	/** プレイヤーを回路の一番最初の場所(始点ボタンの手前)へテレポートする */
	private static void teleportToStart(ServerPlayer p, ServerLevel level, SongRegistry.Entry e) {
		BlockPos anchor = e.start != null ? e.start : (e.repeaters.isEmpty() ? null : e.repeaters.get(0));
		if (anchor == null) {
			return;
		}
		Direction facing = Direction.NORTH;
		if (e.start != null && level.hasChunkAt(e.start)) {
			BlockState st = level.getBlockState(e.start);
			if (st.getBlock() instanceof ButtonBlock && st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
				facing = st.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
			} else if (!e.repeaters.isEmpty()) {
				facing = directionBetween(e.start, e.repeaters.get(0));
			}
		} else if (e.start != null && !e.repeaters.isEmpty()) {
			facing = directionBetween(e.start, e.repeaters.get(0));
		}

		BlockPos stand;
		if (e.start != null) {
			BlockPos front = e.start.relative(facing.getOpposite());
			if (hasFootAndSpace(level, front)) {
				stand = front;
			} else {
				// 空中に回路を建てている場合などは、始点の石ブロック(u=2)の上を安全地帯にする
				BlockPos onSolid = e.start.relative(facing).above();
				stand = hasSpace(level, onSolid) ? onSolid : e.start.above();
			}
		} else {
			stand = anchor.above();
		}

		SongFollow.stopRun(p);
		p.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, Set.of(), facing.toYRot(), 0.0F, false);
	}

	private static Direction directionBetween(BlockPos from, BlockPos to) {
		int dx = to.getX() - from.getX();
		int dz = to.getZ() - from.getZ();
		if (Math.abs(dx) >= Math.abs(dz)) {
			return dx >= 0 ? Direction.EAST : Direction.WEST;
		}
		return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
	}

	private static boolean hasFootAndSpace(ServerLevel level, BlockPos pos) {
		if (!level.hasChunkAt(pos)) {
			return false;
		}
		return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() && hasSpace(level, pos);
	}

	private static boolean hasSpace(ServerLevel level, BlockPos pos) {
		if (!level.hasChunkAt(pos)) {
			return true;
		}
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
				&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
	}

	/**
	 * 信号の先頭(幹のリピーター i)の前後のリピーターを壊して曲を止め、REST_TICKS 後に戻す。
	 * injectIdx が 0 以上なら、戻したあとにその番号の幹のリピーターへ信号を入れて、そこから流す。
	 * @return 壊せたか(前後に壊せるリピーターが無ければ false)
	 */
	static synchronized boolean breakAround(ServerLevel level, SongRegistry.Entry e, int i, int injectIdx) {
		BlockPos before = i - 1 >= 0 ? e.repeaters.get(i - 1) : null;
		BlockPos after = i + 1 < e.repeaters.size() ? e.repeaters.get(i + 1) : null;
		BlockState beforeState = take(level, before);
		BlockState afterState = take(level, after);
		if (beforeState == null && afterState == null) {
			return false;
		}
		TASKS.add(new Task(level, e, level.getGameTime() + REST_TICKS, beforeState == null ? null : before, beforeState,
				afterState == null ? null : after, afterState, injectIdx));
		return true;
	}

	/** リピーターなら、通電していない状態を覚えて壊す。壊せなければ null */
	private static BlockState take(ServerLevel level, BlockPos pos) {
		if (pos == null || !level.hasChunkAt(pos)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.REPEATER)) {
			return null;
		}
		level.destroyBlock(pos, false);
		return state.setValue(BlockStateProperties.POWERED, false);
	}

	public static synchronized void tick(MinecraftServer server) {
		if (TASKS.isEmpty()) {
			return;
		}
		TASKS.removeIf(t -> {
			if (t.level.getGameTime() < t.due) {
				return false;
			}
			if (t.before != null) {
				t.level.setBlock(t.before, t.beforeState, Block.UPDATE_ALL);
			}
			if (t.after != null) {
				t.level.setBlock(t.after, t.afterState, Block.UPDATE_ALL);
			}
			if (t.injectIdx >= 0) {
				SongPlayback.inject(t.level, t.entry, t.injectIdx);
			}
			return true;
		});
	}
}
