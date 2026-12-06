package com.skillmod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 繧ｵ繝ｼ繝舌・tick縺ｧ謚縺ｮ邯咏ｶ壼・逅・ｼ井ｼｸ縺ｳ繧区教縺ｮ蠖薙◆繧雁愛螳壹↑縺ｩ・峨ｒ螳溯｡後☆繧九せ繧ｱ繧ｸ繝･繝ｼ繝ｩ縲・ */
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
	 * 謖・ｮ嗾ick蠕後↓繧｢繧ｯ繧ｷ繝ｧ繝ｳ繧貞ｮ溯｡後☆繧九ゅい繧ｯ繧ｷ繝ｧ繝ｳ縺・true 繧定ｿ斐☆縺ｨ豈師ick邯咏ｶ壹’alse 縺ｧ邨ゆｺ・・	 */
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
