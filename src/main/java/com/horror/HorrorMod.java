package com.horror;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

public class HorrorMod implements ModInitializer {
	private static Story story;

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(Fx.TYPE, Fx.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Choice.TYPE, Choice.CODEC);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			// Safety: the story overwrites blocks, so it only runs in worlds named "...horror...".
			if (server.getWorldData().getLevelName().toLowerCase().contains("horror")) {
				story = new Story(server, handler.getPlayer());
				story.after(60, story::start);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> story = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> { if (story != null) story.tick(); });

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || story == null || !(player instanceof ServerPlayer)) return InteractionResult.PASS;
			if (hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;
			return story.useBlock(hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || story == null) return InteractionResult.PASS;
			if (hand == InteractionHand.MAIN_HAND) story.useEntity(entity.getName().getString());
			return InteractionResult.SUCCESS;
		});
		ServerPlayNetworking.registerGlobalReceiver(Choice.TYPE, (payload, context) -> {
			if (story != null) story.choice(payload.action());
		});
	}
}
