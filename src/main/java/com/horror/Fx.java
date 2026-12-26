package com.horror;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: subtitle, objective, wallet, fade, shop, end screen... */
public record Fx(String kind, String a, String b) implements CustomPacketPayload {
	public static final Type<Fx> TYPE = new Type<>(Identifier.fromNamespaceAndPath("horror", "fx"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Fx::kind, ByteBufCodecs.STRING_UTF8, Fx::a, ByteBufCodecs.STRING_UTF8, Fx::b, Fx::new);
	@Override public Type<Fx> type() { return TYPE; }
}
