package com.skillmod.skill;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * サーバーtickで技の継続処理（伸びる拳の当たり判定など）を実行するスケジューラ。
 */
public final class SkillTickScheduler {

	private static final List<ScheduledTask> TASKS = new ArrayList<>();

	private static final class ScheduledTask {
		int remainingTicks;
		final BooleanSupplier action;

		ScheduledTask(int delayTicks, BooleanSupplier action) {
			this.remainingTicks = delayTicks;
			this.action = action;
		}
	}

	/**
	 * 指定tick後にアクションを実行する。アクションが true を返すと毎tick継続、false で終了。
	 */
	public static void schedule(int delayTicks, BooleanSupplier action) {
		TASKS.add(new ScheduledTask(delayTicks, action));
	}

	public static void tick() {
		if (TASKS.isEmpty()) {
			return;
		}
		Iterator<ScheduledTask> it = TASKS.iterator();
		while (it.hasNext()) {
			ScheduledTask task = it.next();
			if (task.remainingTicks > 0) {
				task.remainingTicks--;
				continue;
			}
			boolean keep = false;
			try {
				keep = task.action.getAsBoolean();
			} catch (Exception ignored) {
			}
			if (!keep) {
				it.remove();
			}
		}
	}
}
