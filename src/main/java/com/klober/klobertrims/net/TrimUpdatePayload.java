package com.klober.klobertrims.net;

import com.klober.klobertrims.KloberTrims;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client to server: the sender's current cosmetic settings as JSON. The server never trusts a
 * client-supplied UUID; it always uses the connection's player.
 */
public record TrimUpdatePayload(String json) implements CustomPacketPayload {
	public static final Identifier ID = KloberTrims.id("update");
	public static final Type<TrimUpdatePayload> TYPE = new Type<>(ID);

	public static final StreamCodec<RegistryFriendlyByteBuf, TrimUpdatePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(16_384),
			TrimUpdatePayload::json,
			TrimUpdatePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
