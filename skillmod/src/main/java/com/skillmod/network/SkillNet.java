package com.skillmod.network;

import com.skillmod.SkillMod;
import com.skillmod.skill.SkillDataManager;
import com.skillmod.skill.SkillDataManager.PlayerState;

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
 * サーバー・クライアント間の通信パケット定義と送受信。
 */
public final class SkillNet {

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, path);
	}

	/** S2C: 解放済み技・選択中技の同期 */
	public record SyncPayload(CompoundTag tag) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(id("sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.COMPOUND_TAG, SyncPayload::tag, SyncPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** S2C: 本のGUIを開く */
	public record OpenBookPayload(int dummy) implements CustomPacketPayload {
		public static final Type<OpenBookPayload> TYPE = new Type<>(id("open_book"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenBookPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, OpenBookPayload::dummy, OpenBookPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** S2C: プレイヤーの技モーション開始通知 */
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

	/** C2S: 技の登録（解放）リクエスト */
	public record UnlockSkillPayload(String skillId) implements CustomPacketPayload {
		public static final Type<UnlockSkillPayload> TYPE = new Type<>(id("unlock_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, UnlockSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, UnlockSkillPayload::skillId, UnlockSkillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S: 技の選択リクエスト */
	public record SelectSkillPayload(String skillId) implements CustomPacketPayload {
		public static final Type<SelectSkillPayload> TYPE = new Type<>(id("select_skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectSkillPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, SelectSkillPayload::skillId, SelectSkillPayload::new);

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

		ServerPlayNetworking.registerGlobalReceiver(UnlockSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> SkillDataManager.tryUnlockSkill(player, payload.skillId()));
		});

		ServerPlayNetworking.registerGlobalReceiver(SelectSkillPayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			ctx.server().execute(() -> SkillDataManager.selectSkill(player, payload.skillId()));
		});
	}

	public static void syncToPlayer(ServerPlayer player) {
		PlayerState state = SkillDataManager.get(player.getUUID());
		CompoundTag tag = new CompoundTag();
		ListTag list = new ListTag();
		for (String id : state.unlockedSkills) {
			list.add(StringTag.valueOf(id));
		}
		tag.put("unlocked", list);
		tag.putString("selected", state.selectedSkill == null ? "" : state.selectedSkill);
		ServerPlayNetworking.send(player, new SyncPayload(tag));
	}

	public static void sendOpenBook(ServerPlayer player) {
		syncToPlayer(player);
		ServerPlayNetworking.send(player, new OpenBookPayload(0));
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
