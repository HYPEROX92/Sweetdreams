package com.horror;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: a button pressed in one of our screens. */
public record Choice(String action) implements CustomPacketPayload {
	public static final Type<Choice> TYPE = new Type<>(Identifier.fromNamespaceAndPath("horror", "choice"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Choice> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Choice::action, Choice::new);
	@Override public Type<Choice> type() { return TYPE; }
}
