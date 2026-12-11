package com.skillmod;

import com.skillmod.SkillMod;
import com.skillmod.SkillDataManager;
import com.skillmod.SkillDataManager.PlayerState;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * 繧ｵ繝ｼ繝舌・繝ｻ繧ｯ繝ｩ繧､繧｢繝ｳ繝磯俣縺ｮ騾壻ｿ｡繝代こ繝・ヨ螳夂ｾｩ縺ｨ騾∝女菫｡縲・ */
public final class SkillNet {

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, path);
	}

	/** S2C: 隗｣謾ｾ貂医∩謚繝ｻ驕ｸ謚樔ｸｭ謚縺ｮ蜷梧悄 */
	public record SyncPayload(CompoundTag tag) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(id("sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.COMPOUND_TAG, SyncPayload::tag, SyncPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** S2C: 譛ｬ縺ｮGUI繧帝幕縺・*/
	public record OpenBookPayload(String animeFilter, String characterFilter) implements CustomPacketPayload {
		public static final Type<OpenBookPayload> TYPE = new Type<>(id("open_book"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenBookPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, OpenBookPayload::animeFilter,
				ByteBufCodecs.STRING_UTF8, OpenBookPayload::characterFilter,
				OpenBookPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** S2C: 繝励Ξ繧､繝､繝ｼ縺ｮ謚繝｢繝ｼ繧ｷ繝ｧ繝ｳ髢句ｧ矩夂衍 */
	public record MotionPayload(String playerUuid, String skillId, int durationTicks) implements CustomPacketPayload {
		public static final Type<MotionPayload> TYPE = new Type<>(id("motion"));
		public static final StreamCodec<RegistryFriendlyByteBuf, MotionPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, MotionPayload::playerUuid,
				ByteBufCodecs.STRING_UTF8, MotionPayload::skillId,
				ByteBufCodecs.VAR_INT, MotionPayload::durationTicks,
				MotionPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S: 謚縺ｮ逋ｻ骭ｲ・郁ｧ｣謾ｾ・峨Μ繧ｯ繧ｨ繧ｹ繝・*/
	public record UnlockSkillPayload(String skillId) implements CustomPacketPayload {
		public static final Type<UnlockSkillPayload> TYPE = new Type<>(id("unlock_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, UnlockSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, UnlockSkillPayload::skillId, UnlockSkillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S: 謚縺ｮ驕ｸ謚槭Μ繧ｯ繧ｨ繧ｹ繝・*/
	public record SelectSkillPayload(String skillId) implements CustomPacketPayload {
		public static final Type<SelectSkillPayload> TYPE = new Type<>(id("select_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, SelectSkillPayload::skillId, SelectSkillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S: Ctrl+ホイールで技を切り替え */
	public record CycleSkillPayload(int direction) implements CustomPacketPayload {
		public static final Type<CycleSkillPayload> TYPE = new Type<>(id("cycle_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CycleSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, CycleSkillPayload::direction, CycleSkillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S: 左クリックで選択中の技を発動 */
	public record ExecuteSkillPayload(int dummy) implements CustomPacketPayload {
		public static final Type<ExecuteSkillPayload> TYPE = new Type<>(id("execute_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ExecuteSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, ExecuteSkillPayload::dummy, ExecuteSkillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void registerServer() {
		PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenBookPayload.TYPE, OpenBookPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MotionPayload.TYPE, MotionPayload.CODEC);

		PayloadTypeRegistry.serverboundPlay().register(UnlockSkillPayload.TYPE, UnlockSkillPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SelectSkillPayload.TYPE, SelectSkillPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CycleSkillPayload.TYPE, CycleSkillPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ExecuteSkillPayload.TYPE, ExecuteSkillPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(UnlockSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> SkillDataManager.tryUnlockSkill(player, payload.skillId()));
		});

		ServerPlayNetworking.registerGlobalReceiver(SelectSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> SkillDataManager.selectSkill(player, payload.skillId()));
		});

		ServerPlayNetworking.registerGlobalReceiver(CycleSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> SkillDataManager.cycleSkill(player, payload.direction()));
		});

		ServerPlayNetworking.registerGlobalReceiver(ExecuteSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> {
				var book = SkillBookData.findHeldBook(player);
				if (!book.isEmpty()) {
					SkillDataManager.executeSelectedSkill(player, book);
				}
			});
		});
	}

	public static void syncToPlayer(ServerPlayer player) {
		ServerPlayNetworking.send(player, new SyncPayload(SkillBookData.toSyncTag(player)));
	}

	public static void sendOpenBook(ServerPlayer player, String animeFilter, String characterFilter) {
		syncToPlayer(player);
		ServerPlayNetworking.send(player, new OpenBookPayload(
				animeFilter == null ? "" : animeFilter,
				characterFilter == null ? "" : characterFilter));
	}

	public static void broadcastMotion(ServerPlayer source, String skillId, int durationTicks) {
		MotionPayload payload = new MotionPayload(source.getUUID().toString(), skillId, durationTicks);
		ServerPlayNetworking.send(source, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(source)) {
			if (watcher != source) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}
}
