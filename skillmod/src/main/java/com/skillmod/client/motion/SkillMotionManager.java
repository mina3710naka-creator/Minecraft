package com.skillmod.client.motion;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import com.skillmod.skill.impl.LuffySkills;

/**
 * クライアント側で各プレイヤーの技モーション再生状態を管理する。
 */
public final class SkillMotionManager {

	private static final Map<String, SkillMotion> MOTIONS = new HashMap<>();
	private static final Map<UUID, ActiveMotion> ACTIVE = new HashMap<>();

	public static final class ActiveMotion {
		public final SkillMotion motion;
		public final int totalTicks;
		public int elapsedTicks = 0;

		public ActiveMotion(SkillMotion motion, int totalTicks) {
			this.motion = motion;
			this.totalTicks = totalTicks;
		}
	}

	static {
		MOTIONS.put(LuffySkills.GOMU_PISTOL_ID, new GomuPistolMotion());
	}

	public static void startMotion(UUID playerUuid, String skillId, int durationTicks) {
		SkillMotion motion = MOTIONS.get(skillId);
		if (motion != null) {
			ACTIVE.put(playerUuid, new ActiveMotion(motion, durationTicks));
		}
	}

	public static ActiveMotion getActive(UUID playerUuid) {
		return ACTIVE.get(playerUuid);
	}

	public static void tick() {
		if (ACTIVE.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, ActiveMotion>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			ActiveMotion am = it.next().getValue();
			am.elapsedTicks++;
			if (am.elapsedTicks >= am.totalTicks) {
				it.remove();
			}
		}
	}
}
